// Live Cloud Sync for Agrobank CC Roster PWA
// Connects directly to the same Firebase project and named Firestore database as the Android app.
import { initializeApp } from 'https://www.gstatic.com/firebasejs/11.6.1/firebase-app.js';
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut
} from 'https://www.gstatic.com/firebasejs/11.6.1/firebase-auth.js';
import {
  doc,
  getDoc,
  getFirestore,
  onSnapshot,
  serverTimestamp,
  setDoc,
  updateDoc
} from 'https://www.gstatic.com/firebasejs/11.6.1/firebase-firestore.js';

const FIREBASE_CONFIG = {
  apiKey: 'AIzaSyCq8GiIvI7IT782dHU0O9KUhoNdN5YPIY8',
  authDomain: 'gen-lang-client-0480113422.firebaseapp.com',
  projectId: 'gen-lang-client-0480113422',
  storageBucket: 'gen-lang-client-0480113422.firebasestorage.app',
  messagingSenderId: '602476006286',
  appId: '1:602476006286:android:ecfab93b019158a4e6f2df'
};

const DATABASE_ID = 'ai-studio-android-agrorost-6145d04f-b927-411b-85b6-6915c7cf48cf';
const ROSTER_DOC_ID = 'jan_2027';
const BOOTSTRAPPED_ADMIN_EMAIL = 'payjackers@gmail.com';

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, DATABASE_ID);
const provider = new GoogleAuthProvider();

let unsubRoster = null;
let currentUser = null;
let isAdmin = false;
let cloudDocExists = false;
let callbacks = null;

function notifyStatus(patch) {
  if (callbacks && typeof callbacks.onStatus === 'function') {
    callbacks.onStatus({
      userEmail: currentUser?.email || '',
      isSignedIn: !!currentUser,
      isAdmin,
      cloudDocExists,
      ...patch
    });
  }
}

async function resolveAdmin(user) {
  if (!user) return false;
  if (user.emailVerified && user.email === BOOTSTRAPPED_ADMIN_EMAIL) return true;
  try {
    const marker = await getDoc(doc(db, 'admins', user.uid));
    return marker.exists();
  } catch (_) {
    return false;
  }
}

function stopRosterListener() {
  if (unsubRoster) {
    unsubRoster();
    unsubRoster = null;
  }
}

function startRosterListener() {
  stopRosterListener();
  if (!currentUser) return;
  const ref = doc(db, 'rosters', ROSTER_DOC_ID);
  unsubRoster = onSnapshot(
    ref,
    (snap) => {
      if (snap.exists()) {
        cloudDocExists = true;
        const data = snap.data();
        if (callbacks && typeof callbacks.onRemoteRoster === 'function') {
          callbacks.onRemoteRoster(data);
        }
        notifyStatus({
          statusText: isAdmin ? 'Live Cloud Sync (Admin)' : 'Live Cloud Sync (Read-Only)',
          isError: false,
          lastUpdatedBy: data.updatedBy || ''
        });
      } else {
        cloudDocExists = false;
        notifyStatus({
          statusText: isAdmin ? 'Signed in (Ready to publish)' : 'Waiting for admin to publish',
          isError: false
        });
      }
    },
    (err) => {
      notifyStatus({
        statusText: err?.message || 'Cloud sync paused (offline)',
        isError: true
      });
    }
  );
}

async function saveCloudRoster(payload) {
  if (!currentUser) {
    return { ok: false, reason: 'not_signed_in' };
  }
  if (!isAdmin) {
    return { ok: false, reason: 'not_admin' };
  }
  const ref = doc(db, 'rosters', ROSTER_DOC_ID);
  const updatedBy = (currentUser.email || currentUser.uid).slice(0, 120);
  try {
    const existing = await getDoc(ref);
    if (!existing.exists()) {
      await setDoc(ref, {
        monthKey: ROSTER_DOC_ID,
        ownerId: currentUser.uid,
        mainRows: payload.mainRows.slice(0, 60),
        ccsTlRows: payload.ccsTlRows.slice(0, 40),
        floorManagerRows: payload.floorManagerRows.slice(0, 10),
        comments: payload.comments,
        otEntries: payload.otEntries,
        changeLogs: payload.changeLogs.slice(0, 100),
        updatedBy,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      cloudDocExists = true;
    } else {
      await updateDoc(ref, {
        mainRows: payload.mainRows.slice(0, 60),
        ccsTlRows: payload.ccsTlRows.slice(0, 40),
        floorManagerRows: payload.floorManagerRows.slice(0, 10),
        comments: payload.comments,
        otEntries: payload.otEntries,
        changeLogs: payload.changeLogs.slice(0, 100),
        updatedBy,
        updatedAt: serverTimestamp()
      });
    }
    notifyStatus({
      statusText: 'Synced to cloud just now',
      isError: false,
      lastUpdatedBy: updatedBy
    });
    return { ok: true };
  } catch (err) {
    notifyStatus({
      statusText: err?.message || 'Cloud save failed',
      isError: true
    });
    return { ok: false, reason: 'error', error: err };
  }
}

async function signInGoogle() {
  try {
    await signInWithPopup(auth, provider);
  } catch (err) {
    const code = err?.code || '';
    if (
      code === 'auth/popup-blocked' ||
      code === 'auth/operation-not-supported-in-this-environment'
    ) {
      await signInWithRedirect(auth, provider);
    } else if (code !== 'auth/popup-closed-by-user' && code !== 'auth/cancelled-popup-request') {
      notifyStatus({ statusText: err?.message || 'Google Sign-In failed', isError: true });
    }
  }
}

async function signOutGoogle() {
  stopRosterListener();
  await signOut(auth);
}

window.AGRO_CLOUD = {
  init(cb) {
    callbacks = cb;
    onAuthStateChanged(auth, async (user) => {
      currentUser = user;
      if (!user) {
        isAdmin = false;
        stopRosterListener();
        notifyStatus({
          statusText: 'Offline / Local Mode',
          isError: false,
          lastUpdatedBy: ''
        });
        return;
      }
      isAdmin = await resolveAdmin(user);
      notifyStatus({
        statusText: isAdmin ? 'Connecting as Admin...' : 'Connecting as Viewer...',
        isError: false
      });
      startRosterListener();
    });
  },
  signInGoogle,
  signOutGoogle,
  saveCloudRoster,
  getStatus() {
    return {
      isSignedIn: !!currentUser,
      userEmail: currentUser?.email || '',
      isAdmin,
      cloudDocExists
    };
  }
};
