const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const VIEWER_UID = "viewer_uid_002";
const EXTRA_ADMIN_UID = "extra_admin_003";
const SPOOF_UID = "spoof_uid_004";
const ROSTER_ID = "jan_2027";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validRosterPayload(ownerId, createdAt, updatedAt) {
  return {
    monthKey: ROSTER_ID,
    ownerId,
    mainRows: [
      {
        row: 6,
        group: "BANGI",
        name: "Muzaffar",
        days: Array(31).fill("7AM"),
        stats: Array(21).fill(0),
      },
    ],
    ccsTlRows: [
      {
        row: 30,
        group: "TL",
        name: "Ainol",
        days: Array(31).fill("9AM"),
        stats: Array(21).fill(0),
      },
    ],
    floorManagerRows: [
      {
        label: "Floor Manager FULL DAY",
        days: Array(31).fill("Ainol"),
      },
    ],
    comments: {
      A6: { author: "Ainol", staff: "Muzaffar (1-Jan)", text: "MC note" },
    },
    otEntries: {
      B6: { timeRange: "5pm-7pm", hours: 2.0, updatedBy: "Ainol", note: "" },
    },
    changeLogs: [
      {
        timestamp: Date.now() - 2000,
        timeText: "01 Jan 2027, 09:00:00 AM",
        type: "SHIFT",
        staff: "Muzaffar",
        unit: "BANGI",
        date: "1-Jan (Fri)",
        from: "7AM",
        to: "8AM",
        detail: "",
      },
    ],
    updatedBy: "payjackers@gmail.com",
    createdAt,
    updatedAt,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write rosters, users, or admins", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("rosters").doc(ROSTER_ID).get());
  await assertFails(unauthDb.collection("rosters").get());
  await assertFails(
    unauthDb.collection("rosters").doc(ROSTER_ID).set(validRosterPayload(ADMIN_UID, now, now))
  );
  await assertFails(unauthDb.collection("users").doc(VIEWER_UID).get());
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
});

test("Bootstrapped verified admin can create, update, and delete roster document", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "payjackers@gmail.com",
      email_verified: true,
    })
    .firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("rosters").doc(ROSTER_ID).set(validRosterPayload(ADMIN_UID, created, created))
  );

  // Partial update mirroring Android/Web sync payload
  await assertSucceeds(
    adminDb.collection("rosters").doc(ROSTER_ID).update({
      mainRows: [
        {
          row: 6,
          group: "BANGI",
          name: "Muzaffar",
          days: Array(31).fill("8AM"),
          stats: Array(21).fill(0),
        },
      ],
      updatedBy: "payjackers@gmail.com",
      updatedAt: updated,
    })
  );

  // Read succeeds by doc ID
  await assertSucceeds(adminDb.collection("rosters").doc(ROSTER_ID).get());

  // Blanket collection list is blocked
  await assertFails(adminDb.collection("rosters").get());

  // Delete succeeds for admin
  await assertSucceeds(adminDb.collection("rosters").doc(ROSTER_ID).delete());
});

test("Email spoof attack (unverified email) is denied admin writes", async () => {
  const spoofDb = testEnv
    .authenticatedContext(SPOOF_UID, {
      email: "payjackers@gmail.com",
      email_verified: false,
    })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofDb.collection("rosters").doc(ROSTER_ID).set(validRosterPayload(SPOOF_UID, now, now))
  );
});

test("Signed-in viewer can read roster doc but cannot list or modify", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("rosters")
      .doc(ROSTER_ID)
      .set(validRosterPayload(ADMIN_UID, created, created));
  });

  const viewerDb = testEnv
    .authenticatedContext(VIEWER_UID, {
      email: "staff@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(viewerDb.collection("rosters").doc(ROSTER_ID).get());
  await assertFails(viewerDb.collection("rosters").get());
  await assertFails(
    viewerDb.collection("rosters").doc(ROSTER_ID).update({
      updatedBy: "attacker",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(viewerDb.collection("rosters").doc(ROSTER_ID).delete());
});

test("Admin marker document grants update access and blocks self-escalation", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("rosters")
      .doc(ROSTER_ID)
      .set(validRosterPayload(ADMIN_UID, created, created));
    await db.collection("admins").doc(EXTRA_ADMIN_UID).set({ enabled: true });
  });

  const extraAdminDb = testEnv
    .authenticatedContext(EXTRA_ADMIN_UID, {
      email: "tl@example.com",
      email_verified: true,
    })
    .firestore();

  // Can read own admin marker
  await assertSucceeds(extraAdminDb.collection("admins").doc(EXTRA_ADMIN_UID).get());
  // Cannot read someone else's marker or list admins
  await assertFails(extraAdminDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(extraAdminDb.collection("admins").get());
  // Can update roster
  await assertSucceeds(
    extraAdminDb.collection("rosters").doc(ROSTER_ID).update({
      updatedBy: "tl@example.com",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Regular viewer cannot self-assign admin role
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID).firestore();
  await assertFails(viewerDb.collection("admins").doc(VIEWER_UID).set({ enabled: true }));
});

test("Shadow updates, immutable field mutations, future timestamps, and bad IDs fail", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "payjackers@gmail.com",
      email_verified: true,
    })
    .firestore();
  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    adminDb.collection("rosters").doc(ROSTER_ID).set(validRosterPayload(ADMIN_UID, created, created))
  );

  // Shadow/ghost field
  await assertFails(
    adminDb.collection("rosters").doc(ROSTER_ID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation
  await assertFails(
    adminDb.collection("rosters").doc(ROSTER_ID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable ownerId mutation
  await assertFails(
    adminDb.collection("rosters").doc(ROSTER_ID).update({
      ownerId: VIEWER_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    adminDb.collection("rosters").doc(ROSTER_ID).update({
      updatedBy: "payjackers@gmail.com",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Extra @DocumentId 'id' field rejected on create
  const badPayload = validRosterPayload(ADMIN_UID, created, created);
  badPayload.monthKey = "feb_2027";
  badPayload.id = "feb_2027";
  await assertFails(adminDb.collection("rosters").doc("feb_2027").set(badPayload));

  // Invalid doc ID rejected
  await assertFails(adminDb.collection("rosters").doc("bad id!").get());
});

test("Per-user preferences strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(VIEWER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(EXTRA_ADMIN_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(VIEWER_UID).set({
      userId: VIEWER_UID,
      pinnedStaffRow: 6,
      rememberDefaultFilters: true,
      defaultGroupFilter: "BANGI",
      defaultShiftFilter: "all",
      defaultCompactDaily: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(VIEWER_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(VIEWER_UID).update({
      pinnedStaffRow: 12,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(VIEWER_UID).get());
  await assertFails(
    bobDb.collection("users").doc(VIEWER_UID).update({
      pinnedStaffRow: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").get());
});
