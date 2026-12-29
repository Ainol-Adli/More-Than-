package com.example.data

object DefaultRosterData {

    const val ROSTER_MONTH_NAME: String = "January"
    const val ROSTER_MONTH_SHORT: String = "Jan"
    const val ROSTER_YEAR: Int = 2027
    const val ROSTER_MONTH_LABEL: String = "January 2027"
    const val ROSTER_MONTH_SHORT_LABEL: String = "Jan 2027"
    const val ROSTER_FILE_TAG: String = "Jan2027"
    const val ROSTER_MONTH_CALENDAR: Int = java.util.Calendar.JANUARY

    val DATES: List<RosterDate> = listOf(
        RosterDate("1-Jan", "Fri", "New Year"),
        RosterDate("2-Jan", "Sat"),
        RosterDate("3-Jan", "Sun"),
        RosterDate("4-Jan", "Mon"),
        RosterDate("5-Jan", "Tue"),
        RosterDate("6-Jan", "Wed"),
        RosterDate("7-Jan", "Thu"),
        RosterDate("8-Jan", "Fri"),
        RosterDate("9-Jan", "Sat"),
        RosterDate("10-Jan", "Sun"),
        RosterDate("11-Jan", "Mon"),
        RosterDate("12-Jan", "Tue", "Verbal Communication Training"),
        RosterDate("13-Jan", "Wed"),
        RosterDate("14-Jan", "Thu"),
        RosterDate("15-Jan", "Fri"),
        RosterDate("16-Jan", "Sat"),
        RosterDate("17-Jan", "Sun"),
        RosterDate("18-Jan", "Mon"),
        RosterDate("19-Jan", "Tue", "Salary"),
        RosterDate("20-Jan", "Wed"),
        RosterDate("21-Jan", "Thu"),
        RosterDate("22-Jan", "Fri", "Thaipusam"),
        RosterDate("23-Jan", "Sat"),
        RosterDate("24-Jan", "Sun"),
        RosterDate("25-Jan", "Mon"),
        RosterDate("26-Jan", "Tue"),
        RosterDate("27-Jan", "Wed"),
        RosterDate("28-Jan", "Thu"),
        RosterDate("29-Jan", "Fri"),
        RosterDate("30-Jan", "Sat"),
        RosterDate("31-Jan", "Sun")
    )

    val COL_LETTERS: List<String> = listOf(
        "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z",
        "AA", "AB", "AC", "AD", "AE", "AF", "AG", "AH"
    )

    val CALENDAR_WEEKDAYS: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    // Jan 1, 2027 falls on Friday (column index 4 in Mon..Sun)
    const val MONTH_START_OFFSET: Int = 4

    val CALENDAR_WEEKS: List<List<Int?>> = listOf(
        listOf(null, null, null, null, 0, 1, 2),
        listOf(3, 4, 5, 6, 7, 8, 9),
        listOf(10, 11, 12, 13, 14, 15, 16),
        listOf(17, 18, 19, 20, 21, 22, 23),
        listOf(24, 25, 26, 27, 28, 29, 30)
    )

    // Starts empty for January 2027 (ready for new notes & WhatsApp .txt import)
    val DEFAULT_COMMENTS: Map<String, RosterComment> = emptyMap()

    val DEFAULT_MAIN_ROWS: List<StaffRow> = listOf(
        StaffRow(7, "BANGI", "Muzaffar",
            listOf("PH","11AM","9AM","7AM","10AM","8AM","OFF","OFF","9AM","11AM","8AM","OFF","OFF","11AM","OFF","11AM","9AM","AL/URL","OFF","OFF","9AM","9AM","9AM","11AM","9AM","OFF","OFF","7AM","OFF","11AM","9AM"),
            listOf(6,2,2,8,1,10,19,1,0,0,0,0,0,0,0,0,0,0,0,0,29)),
        StaffRow(6, "BANGI", "Shuhada",
            listOf("PH","11AM","9AM","7AM","OFF","OFF","9AM","10AM","OFF","OFF","8AM","11AM","AL","OFF","OFF","11AM","9AM","AL","OFF","OFF","8AM","9AM","11AM","9AM","9AM","OFF","9AM","7AM","OFF","11AM","9AM"),
            listOf(5,2,2,8,1,10,18,2,0,2,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(13, "BANGI", "Ahmad Mujahid",
            listOf("9AM","9AM","11AM","10AM","7AM","OFF","OFF","8AM","9AM","11AM","9AM","OFF","OFF","9AM","OFF","9AM","11AM","8AM","OFF","OFF","11AM","PH","9AM","11AM","9AM","OFF","OFF","7AM","OFF","9AM","11AM"),
            listOf(6,2,2,9,1,10,20,0,0,0,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(10, "BANGI", "Iqmal",
            listOf("PH","9AM","11AM","OFF","7AM","Biz","OFF","OFF","11AM","9AM","OFF","T","7AM","OFF","OFF","9AM","11AM","OFF","9AM","8AM","OFF","9AM","11AM","9AM","8AM","7AM","OFF","OFF","10AM","9AM","11AM"),
            listOf(5,3,2,7,1,10,20,0,1,0,0,0,0,0,0,0,0,0,0,0,29)),
        StaffRow(9, "BANGI", "Ashikhin",
            listOf("PH","OFF","OFF","11AM","9AM","8AM","AL/URL","AL","OFF","OFF","AL","AL","AL","11AM","9AM","OFF","OFF","11AM","11AM","9AM","7AM","11AM","OFF","OFF","8AM","7AM","10AM","10AM","9AM","OFF","OFF"),
            listOf(5,2,2,4,2,10,15,5,0,4,0,0,0,0,0,0,0,0,0,0,29)),
        StaffRow(25, "BANGI", "Amir Syahmi",
            listOf("9AM","OFF","OFF","9AM","11AM","11AM","9AM","10AM","OFF","OFF","11AM","9AM","7AM","10AM","11AM","OFF","OFF","9AM","8AM","9AM","AL","PH","OFF","OFF","AL","11AM","9AM","8AM","7AM","OFF","OFF"),
            listOf(5,2,2,7,2,10,18,2,0,2,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(11, "BANGI BIZ", "Dalilah - AGRONETBIZ Hotline",
            listOf("9AM","OFF","OFF","Biz","Biz","AL","AL","AL","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","PH","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF"),
            listOf(0,0,0,1,0,10,1,3,0,3,0,0,0,0,0,0,0,0,0,0,14)),
        StaffRow(8, "BANGI", "Shasya",
            listOf("PH","OFF","OFF","11AM","9AM","11AM","RL","AL","11AM","9AM","OFF","OFF","11AM","10AM","11AM","OFF","OFF","8AM","9AM","10AM","7AM","9AM","OFF","OFF","AL","7AM","11AM","8AM","RL","OFF","OFF"),
            listOf(6,2,2,4,2,10,16,4,0,2,0,0,0,2,0,0,0,0,0,0,30)),
        StaffRow(28, "BANGI", "Fatin Nadwa",
            listOf("11AM","OFF","OFF","9AM","11AM","9AM","11AM","9AM","OFF","OFF","AL","9AM","11AM","9AM","8AM","OFF","OFF","9AM","8AM","10AM","7AM","PH","OFF","OFF","11AM","11AM","9AM","9AM","7AM","OFF","OFF"),
            listOf(6,2,2,8,1,10,19,1,0,1,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(12, "BANGI BIZ", "Zaid - AGRONETBIZ Hotline",
            listOf("9AM","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","AL/URL","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","AL/RL","Biz","PH","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF"),
            listOf(0,0,0,1,0,10,1,2,0,0,0,0,0,0,0,0,0,0,0,0,11)),
        StaffRow(18, "HQ", "Asraff",
            listOf("PH","11AM","9AM","Biz","OFF","OFF","7AM","11AM","9AM","11AM","OFF","7AM","Biz","OFF","OFF","9AM","11AM","10AM","7AM","OFF","OFF","9AM","9AM","9AM","11AM","10AM","OFF","11AM","8AM","OFF","OFF"),
            listOf(6,3,1,6,2,10,20,0,0,0,0,0,0,0,0,0,0,0,0,0,28)),
        StaffRow(21, "HQ", "Faiz",
            listOf("9AM","9AM","11AM","8AM","OFF","OFF","7AM","OFF","11AM","9AM","10AM","OFF","OFF","8AM","7AM","11AM","9AM","OFF","OFF","11AM","9AM","PH","11AM","9AM","OFF","9AM","7AM","OFF","OFF","9AM","11AM"),
            listOf(6,3,2,8,1,10,20,0,0,0,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(26, "HQ", "Auni",
            listOf("PH","9AM","11AM","OFF","11AM","9AM","OFF","7AM","9AM","9AM","OFF","OFF","8AM","7AM","11AM","9AM","11AM","OFF","OFF","11AM","9AM","9AM","11AM","9AM","OFF","OFF","7AM","OFF","OFF","9AM","9AM"),
            listOf(6,3,1,10,0,10,20,0,0,0,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(19, "HQ", "Sapira",
            listOf("PH","11AM","9AM","OFF","OFF","7AM","OFF","OFF","11AM","9AM","7AM","8AM","OFF","OFF","10AM","9AM","9AM","7AM","9AM","OFF","OFF","11AM","9AM","11AM","10AM","9AM","OFF","OFF","11AM","11AM","9AM"),
            listOf(6,3,1,8,2,10,20,0,0,0,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(16, "HQ BIZ", "Natasya - AGRONETBIZ Hotline",
            listOf("PH","OFF","OFF","AL","AL","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","9AM","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF"),
            listOf(0,0,0,1,0,10,1,2,0,2,0,0,0,0,0,0,0,0,0,0,13)),
        StaffRow(17, "HQ", "Adib",
            listOf("PH","OFF","OFF","AL","AL","AL","11AM","9AM","OFF","OFF","9AM","11AM","9AM","7AM","7AM","OFF","OFF","10AM","11AM","9AM","10AM","11AM","OFF","OFF","7AM","11AM","OFF","OFF","8AM","9AM","11AM"),
            listOf(6,3,1,5,2,10,17,3,0,3,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(24, "HQ", "Sharifah Nadia",
            listOf("11AM","OFF","OFF","11AM","Biz","7AM","10AM","7AM","OFF","OFF","9AM","11AM","10AM","Biz","Biz","OFF","OFF","Biz","7AM","9AM","11AM","PH","OFF","OFF","11AM","8AM","RL","AL","AL","OFF","OFF"),
            listOf(5,3,1,2,2,10,17,3,0,2,0,0,0,1,0,0,0,0,0,0,26)),
        StaffRow(29, "HQ", "Batrisyia",
            listOf("9AM","OFF","OFF","9AM","8AM","RL","11AM","11AM","OFF","OFF","10AM","7AM","11AM","9AM","7AM","OFF","OFF","11AM","9AM","7AM","10AM","PH","OFF","OFF","9AM","9AM","11AM","9AM","9AM","OFF","OFF"),
            listOf(5,3,1,8,2,10,19,1,0,0,0,0,0,1,0,0,0,0,0,0,30)),
        StaffRow(20, "HQ", "Amir Nurdin",
            listOf("PH","OFF","OFF","AL","AL","11AM","10AM","7AM","OFF","OFF","11AM","T","9AM","11AM","9AM","OFF","OFF","9AM","7AM","11AM","9AM","9AM","OFF","OFF","7AM","11AM","8AM","9AM","10AM","OFF","OFF"),
            listOf(5,3,1,6,2,10,18,2,1,2,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(22, "HQ", "Aziella",
            listOf("11AM","OFF","OFF","10AM","8AM","9AM","7AM","11AM","OFF","OFF","9AM","7AM","9AM","RL","AL","OFF","OFF","9AM","AL","9AM","11AM","PH","OFF","OFF","10AM","9AM","7AM","11AM","11AM","OFF","OFF"),
            listOf(5,3,1,6,2,10,17,3,0,2,0,0,0,1,0,0,0,0,0,0,30)),
        StaffRow(27, "HQ BIZ", "Alif Zikry - AGRONETBIZ Hotline",
            listOf("9AM","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","9AM","AL","AL","AL","OFF","OFF","AL","Biz","Biz","Biz","PH","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF"),
            listOf(0,0,0,2,0,10,2,4,0,4,0,0,0,0,0,0,0,0,0,0,16)),
        StaffRow(15, "HQ", "Wahida",
            listOf("9AM","OFF","OFF","11AM","9AM","10AM","8AM","9AM","OFF","OFF","11AM","T","9AM","7AM","9AM","OFF","OFF","11AM","10AM","7AM","AL","PH","OFF","OFF","7AM","8AM","9AM","11AM","11AM","OFF","OFF"),
            listOf(5,3,2,6,2,10,19,1,1,1,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(23, "HQ", "Adam Muzni",
            listOf("PH","OFF","OFF","8AM","10AM","11AM","9AM","11AM","OFF","OFF","7AM","T","11AM","8AM","11AM","OFF","OFF","7AM","11AM","9AM","AL","PH","OFF","OFF","AL","AL","AL","AL","AL","OFF","OFF"),
            listOf(5,2,2,2,1,10,13,6,1,6,0,0,0,0,0,0,0,0,0,0,29))
    )

    val DEFAULT_CCS_TL_ROWS: List<StaffRow> = listOf(
        StaffRow(41, "CCS", "Aliff Khandi",
            listOf("11AM","OFF","OFF","AL","7AM","9AM","Biz","8AM","OFF","OFF","11AM","9AM","7AM","9AM","8AM","OFF","OFF","11AM","9AM","Biz","11AM","PH","OFF","OFF","9AM","10AM","11AM","9AM","9AM","OFF","OFF"),
            listOf(5,2,2,7,1,10,19,1,0,1,0,0,0,0,0,0,0,0,0,0,28)),
        StaffRow(42, "CCS", "Syamil",
            listOf("PH","OFF","OFF","7AM","9AM","10AM","11AM","Biz","OFF","OFF","Biz","11AM","8AM","9AM","9AM","OFF","OFF","9AM","11AM","8AM","9AM","11AM","OFF","OFF","11AM","9AM","10AM","9AM","7AM","OFF","OFF"),
            listOf(5,2,2,7,2,10,20,0,0,0,0,0,0,0,0,0,0,0,0,0,28)),
        StaffRow(43, "CCS", "Amirul Asyraf",
            listOf("9AM","OFF","OFF","9AM","11AM","9AM","9AM","9AM","OFF","OFF","7AM","8AM","9AM","11AM","10AM","OFF","OFF","7AM","10AM","11AM","AL","PH","OFF","OFF","AL","AL","8AM","11AM","11AM","OFF","OFF"),
            listOf(5,2,2,6,2,10,17,3,0,3,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(44, "CCS", "Azwan",
            listOf("PH","RL","9AM","OFF","OFF","7AM","8AM","OFF","9AM","11AM","9AM","OFF","10AM","OFF","OFF","11AM","9AM","OFF","OFF","7AM","8AM","9AM","9AM","11AM","OFF","OFF","11AM","10AM","9AM","11AM","9AM"),
            listOf(5,2,2,8,2,10,19,1,0,0,0,0,0,1,0,0,0,0,0,0,30)),
        StaffRow(52, "TL", "Hazim",
            listOf("PH","9AM","11AM","OFF","OFF","11AM","9AM","OFF","11AM","9AM","OFF","OFF","9AM","10AM","OFF","9AM","11AM","OFF","OFF","11AM","9AM","9AM","11AM","9AM","AL","AL","OFF","OFF","10AM","9AM","11AM"),
            listOf(7,0,0,9,2,10,18,2,0,2,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(53, "TL", "Zaidatul",
            listOf("9AM","OFF","OFF","11AM","9AM","9AM","11AM","9AM","OFF","OFF","9AM","9AM","10AM","11AM","URL","OFF","OFF","9AM","11AM","9AM","10AM","PH","OFF","OFF","9AM","11AM","11AM","9AM","11AM","OFF","OFF"),
            listOf(7,0,0,10,2,10,19,0,0,0,0,0,0,0,0,0,0,0,0,0,29)),
        StaffRow(54, "TL", "Mohd Ainol",
            listOf("PH","OFF","OFF","BL","BL","BL","BL","BL","OFF","OFF","11AM","T","11AM","9AM","9AM","OFF","OFF","11AM","9AM","10AM","11AM","11AM","OFF","OFF","11AM","9AM","9AM","11AM","9AM","OFF","OFF"),
            listOf(7,0,0,6,1,10,15,5,1,0,5,0,0,0,0,0,0,0,0,0,30))
    )

    val DEFAULT_FLOOR_MANAGER_ROWS: List<FloorManagerRow> = listOf(
        FloorManagerRow(
            "Floor Manager FULL DAY",
            listOf("Zai","Hazim","Hazim","Zai","Zai","Zai","Hazim","Zai","Hazim","Hazim","Zai","Zai","Hazim","Ainol","Ainol","Hazim","Hazim","Zai","Ainol","Zai","Hazim","Hazim","Hazim","Hazim","Zai","Ainol","Ainol","Zai","Ainol","Hazim","Hazim")
        ),
        FloorManagerRow("Floor Manager TEMPORARY (9-10am)", List(31) { "" }),
        FloorManagerRow("Floor Manager TEMPORARY (9-11am)", List(31) { "" }),
        FloorManagerRow(
            "Floor Manager TEMPORARY (5-7pm)",
            listOf("","","","","","Hazim","Zai","","","","Ainol","Ainol","Ainol","Zai","","","","Ainol","Zai","Hazim","Ainol","Ainol","","","Ainol","Zai","Zai","Ainol","Zai","","")
        ),
        FloorManagerRow("Floor Manager TEMPORARY (6-7pm)", List(31) { "" })
    )

    // Starts empty for January 2027 (ready for Jan 2027 OT Tracker import & Admin entries)
    val DEFAULT_OT_ENTRIES: Map<String, OtEntry> = emptyMap()

    // Verified Staff ID & Official Full Name directory (keyed by StaffRow.row)
    val STAFF_DIRECTORY: Map<Int, Pair<String, String>> = mapOf(
        // BANGI (8)
        7 to ("A7936" to "MOHAMAD MUZAFFAR BIN MALEK"),
        6 to ("A6917" to "NOR SHUHADA BINTI MOHAMMAD ABDUL RASID"),
        13 to ("A8422" to "AHMAD MUJAHID BIN MOHD MASHKURI"),
        10 to ("A6973" to "IQMAL SHAFIQ BIN JAAFAR"),
        9 to ("A6980" to "NURUL ASHIKHIN KHATU BINTI ABDUL RAZAK"),
        25 to ("A8379" to "MUHAMMAD AMIR SYAHMI BIN MOHD SUKERI"),
        8 to ("A4621" to "SHAZANA ATIQAH BINTI ABDUL AZIZ"),
        28 to ("A8697" to "FATIN NADWA BINTI MOHAMMED"),
        // BANGI BIZ (2)
        11 to ("A8295" to "NUR DALILAH BINTI MOHD ZAMRI"),
        12 to ("A5574" to "ZAID BIN AB HADI"),
        // HQ (11)
        18 to ("A8245" to "MOHAMMAD AL ASRAFF BIN ANNIE"),
        21 to ("A8313" to "MUHAMMAD FAIZ BIN MOHD ARIFFIN"),
        26 to ("A8394" to "AUNI RASYIDAH BINTI AMIZA"),
        19 to ("A8291" to "SAPIRA BINTI JAWIL"),
        17 to ("A7829" to "MUHAMAD ADIB BIN YAZID"),
        24 to ("A8380" to "SHARIFAH NADIA BINTI SAYID BAB"),
        29 to ("A8720" to "NIK NUR BATRISYIA BINTI NIK MOHD IZANI"),
        20 to ("A4411" to "AMIR NURDIN BIN AHMAD BHARI"),
        22 to ("A8350" to "NURUL AZIELLA BINTI JOS @ JOSINI"),
        15 to ("A7605" to "UMMU WAHIDA BINTI AHMAD FUZAL"),
        23 to ("A8381" to "MUHAMAD ADAM BIN MUZNI"),
        // HQ BIZ (2)
        16 to ("A7658" to "YUSRINA NATASYA ATIQA BINTI YUSRI AZMAN"),
        27 to ("A8418" to "ALIF ZIKRY BIN ZABIDI"),
        // CCS (4)
        41 to ("A7052" to "MOHAMAD ALIF BIN MOHAMED KHANDI"),
        42 to ("A6867" to "MOHAMAD SYAMIL BIN JUMARI"),
        43 to ("A7425" to "AMIRUL ASYRAF BIN MOHAMMAD FADZIL"),
        44 to ("A7659" to "AZWAN IZANI BIN SHAFIE"),
        // TL (3)
        52 to ("A6424" to "MUHAMMAD HAZIM BIN MOHD ASRI"),
        53 to ("A7154" to "ZAIDATUL AFIQAH BT ZULKARNAIN"),
        54 to ("A4627" to "MOHD AINOL ADLI BIN ABDUL RAHMAN")
    )

    fun defaultSnapshot(): RosterSnapshot = RosterSnapshot(
        updatedAt = 0L,
        comments = DEFAULT_COMMENTS,
        otEntries = DEFAULT_OT_ENTRIES,
        mainRows = DEFAULT_MAIN_ROWS,
        ccsTlRows = DEFAULT_CCS_TL_ROWS,
        floorManagerRows = DEFAULT_FLOOR_MANAGER_ROWS,
        changeLogs = emptyList()
    )
}
