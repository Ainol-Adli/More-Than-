package com.example.data

object DefaultRosterData {

    val DATES: List<RosterDate> = listOf(
        RosterDate("1-Dec", "Tue"),
        RosterDate("2-Dec", "Wed"),
        RosterDate("3-Dec", "Thu"),
        RosterDate("4-Dec", "Fri"),
        RosterDate("5-Dec", "Sat"),
        RosterDate("6-Dec", "Sun"),
        RosterDate("7-Dec", "Mon"),
        RosterDate("8-Dec", "Tue"),
        RosterDate("9-Dec", "Wed"),
        RosterDate("10-Dec", "Thu"),
        RosterDate("11-Dec", "Fri", "Keputeraan Sultan Selangor"),
        RosterDate("12-Dec", "Sat"),
        RosterDate("13-Dec", "Sun"),
        RosterDate("14-Dec", "Mon"),
        RosterDate("15-Dec", "Tue"),
        RosterDate("16-Dec", "Wed"),
        RosterDate("17-Dec", "Thu"),
        RosterDate("18-Dec", "Fri"),
        RosterDate("19-Dec", "Sat"),
        RosterDate("20-Dec", "Sun", "Salary"),
        RosterDate("21-Dec", "Mon"),
        RosterDate("22-Dec", "Tue"),
        RosterDate("23-Dec", "Wed"),
        RosterDate("24-Dec", "Thu"),
        RosterDate("25-Dec", "Fri", "Christmas"),
        RosterDate("26-Dec", "Sat"),
        RosterDate("27-Dec", "Sun"),
        RosterDate("28-Dec", "Mon"),
        RosterDate("29-Dec", "Tue"),
        RosterDate("30-Dec", "Wed"),
        RosterDate("31-Dec", "Thu")
    )

    val COL_LETTERS: List<String> = listOf(
        "D", "E", "F", "G", "H", "I", "J", "K", "L", "M", "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z",
        "AA", "AB", "AC", "AD", "AE", "AF", "AG", "AH"
    )

    val CALENDAR_WEEKDAYS: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    // Dec 1, 2026 falls on Tuesday (column index 1 in Mon..Sun)
    const val DEC_2026_START_OFFSET: Int = 1

    val CALENDAR_WEEKS: List<List<Int?>> = listOf(
        listOf(null, 0, 1, 2, 3, 4, 5),
        listOf(6, 7, 8, 9, 10, 11, 12),
        listOf(13, 14, 15, 16, 17, 18, 19),
        listOf(20, 21, 22, 23, 24, 25, 26),
        listOf(27, 28, 29, 30, null, null, null)
    )

    val DEFAULT_COMMENTS: Map<String, RosterComment> = linkedMapOf(
        "D6" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Shuhada (1-Dec)", "AYAH WARDED"),
        "D12" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Zaid (1-Dec)", "FORCE URL"),
        "D17" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Adib (1-Dec)", "AL REJECTED: EXCEED 3 AGENTS (Reply: Special approval 27/11/26)"),
        "D27" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Alif Zikry (1-Dec)", "FORCE URL"),
        "D29" to RosterComment("SITI ZAKIAH BINTI HAMID", "Batrisyia (1-Dec)", "High Fever"),
        "E6" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Shuhada (2-Dec)", "AYAH WARDED"),
        "E7" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Muzaffar (2-Dec)", "FORCE AL"),
        "E8" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Shasya (2-Dec)", "Anak kurang sihat (demam selesema)"),
        "E27" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Alif Zikry (2-Dec)", "FORCE AL"),
        "E41" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Aliff Khandi (2-Dec)", "Anak sulong influenza A, lil’ baby demam panas & wife sudah mula ada symptom (sakit badan & demam)"),
        "F12" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Zaid (3-Dec)", "Isteri kerja, tiada orang lain boleh jaga baby demam influenza"),
        "F21" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Faiz (3-Dec)", "Batuk, demam & sakit tekak (will proceed with influenza test since an on and off fever since Monday)"),
        "F41" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Aliff Khandi (3-Dec)", "Anak sulong influenza A, lil’ baby demam panas & wife sudah mula ada symptom (sakit badan & demam)"),
        "G41" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Aliff Khandi (4-Dec)", "Anak sulong influenza A, lil’ baby demam panas & wife sudah mula ada symptom (sakit badan & demam)"),
        "H6" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Shuhada (5-Dec)", "SWAP WITH DALILAH"),
        "H9" to RosterComment("ZAIDATUL AFIQAH BINTI ZULKARNAIN", "Ashikhin (5-Dec)", "UPL - Sakit senggugut"),
        "H11" to RosterComment("NUR DALILAH BINTI MOHD ZAMRI", "Dalilah (5-Dec)", "Swap od with shu"),
        "H21" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Faiz (5-Dec)", "SWAP WITH NADIA"),
        "H24" to RosterComment("MOHAMMAD AL ASRAFF BIN ANNIE", "Sharifah Nadia (5-Dec)", "SWAP OD WITH FAIZ"),
        "H43" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Amirul Asyraf (5-Dec)", "migraine vertigo"),
        "I6" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Shuhada (6-Dec)", "SWAP WITH DALILAH"),
        "I11" to RosterComment("NUR DALILAH BINTI MOHD ZAMRI", "Dalilah (6-Dec)", "Swap od with shu"),
        "I29" to RosterComment("NIK NUR BATRISYIA BINTI NIK MOHD IZANI", "Batrisyia (6-Dec)", "SWAPPED OD WITH NADWA"),
        "I43" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Amirul Asyraf (6-Dec)", "migraine vertigo"),
        "J8" to RosterComment("MOHD AINOL ADLI BIN ABDUL RAHMAN", "Shasya (7-Dec)", "Anak demam panas, batuk2 tak boleh tidur sampai 4am"),
        "J16" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Natasya (7-Dec)", "AL REJECTED: EXCEED 3 AGENTS (Reply: Special approval 27/11/26)"),
        "M16" to RosterComment("YUSRINA NATASYA ATIQA BINTI YUSRI AZMAN", "Natasya (10-Dec)", "HALF DAY AL"),
        "P17" to RosterComment("MUHAMAD ADIB BIN YAZID", "Adib (13-Dec)", "Swap with Asraff"),
        "P18" to RosterComment("MUHAMAD ADIB BIN YAZID", "Asraff (13-Dec)", "Swap with Adib"),
        "R16" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Natasya (15-Dec)", "SDA'S INITIATIVE - WORK DURING WEEKEND DUE TO INSUFFICIENT STAFF"),
        "V43" to RosterComment("AMIRUL ASYRAF BIN MOHAMMAD FADZIL", "Amirul Asyraf (19-Dec)", "Swap Off Day w Yusrina, Nash approved"),
        "W43" to RosterComment("AMIRUL ASYRAF BIN MOHAMMAD FADZIL", "Amirul Asyraf (20-Dec)", "swap Off Day w Yusrina, Nash approved"),
        "AB17" to RosterComment("ALIF ZIKRY BIN ZABIDI", "Adib (25-Dec)", "SWAP PH WITH ADIB"),
        "AB20" to RosterComment("AMIR NURDIN BIN AHMAD BHARI", "Amir Nurdin (25-Dec)", "SWAP PH WITH SNADIA"),
        "AB27" to RosterComment("ALIF ZIKRY BIN ZABIDI", "Alif Zikry (25-Dec)", "SWAP PH WITH ADIB"),
        "AC10" to RosterComment("IQMAL SHAFIQ BIN JAAFAR", "Iqmal (26-Dec)", "SWAP WITH ADAM"),
        "AC20" to RosterComment("AMIR NURDIN BIN AHMAD BHARI", "Amir Nurdin (26-Dec)", "SWAP OFFDAY WITH FAIZ"),
        "AC23" to RosterComment("IQMAL SHAFIQ BIN JAAFAR", "Adam Muzni (26-Dec)", "SWAP WITH IQMAL"),
        "AD20" to RosterComment("AMIR NURDIN BIN AHMAD BHARI", "Amir Nurdin (27-Dec)", "SWAP OFFDAY WITH FAIZ"),
        "AE6" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Shuhada (28-Dec)", "AL REJECTED: EXCEED 3 AGENTS"),
        "AE20" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Amir Nurdin (28-Dec)", "AL REJECTED: EXCEED 3 AGENTS"),
        "AG12" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Zaid (30-Dec)", "AL REJECTED: EXCEED 3 AGENTS"),
        "AH12" to RosterComment("MUHAMMAD ARIS AIZAT BIN ABDULLAH", "Zaid (31-Dec)", "AL REJECTED: EXCEED 3 AGENTS")
    )

    val DEFAULT_MAIN_ROWS: List<StaffRow> = listOf(
        StaffRow(6, "BANGI", "Shuhada",
            listOf("CL","CL","8AM","OFF","9AM","11AM","OFF","9AM","7AM","10AM","7AM","OFF","OFF","9AM","11AM","9AM","10AM","9AM","OFF","OFF","9AM","8AM","7AM","9AM","PH","OFF","OFF","11AM","9AM","9AM","11AM"),
            listOf(4,3,2,9,2,8,20,2,0,0,0,0,0,0,2,0,0,0,0,0,30)),
        StaffRow(7, "BANGI", "Muzaffar",
            listOf("8AM","AL","11AM","9AM","OFF","OFF","AL","10AM","9AM","9AM","11AM","OFF","OFF","9AM","7AM","11AM","9AM","9AM","OFF","OFF","7AM","11AM","8AM","7AM","PH","OFF","OFF","AL/RL","11AM","11AM","10AM"),
            listOf(6,3,2,6,2,8,19,2,0,2,0,0,0,0,0,0,0,0,0,0,29)),
        StaffRow(8, "BANGI", "Shasya",
            listOf("11AM","EL","9AM","10AM","OFF","OFF","EL","8AM","11AM","9AM","10AM","OFF","OFF","11AM","9AM","8AM","9AM","7AM","OFF","OFF","7AM","9AM","11AM","11AM","9AM","OFF","OFF","AL","AL","AL","AL"),
            listOf(5,2,2,6,2,8,17,6,0,4,0,2,0,0,0,0,0,0,0,0,31)),
        StaffRow(9, "BANGI", "Ashikhin",
            listOf("8AM","9AM","OFF","OFF","MC","9AM","7AM","7AM","9AM","OFF","9AM","11AM","9AM","10AM","7AM","OFF","OFF","11AM","9AM","11AM","9AM","8AM","OFF","OFF","9AM","9AM","11AM","9AM","9AM","OFF","9AM"),
            listOf(4,3,2,12,1,8,22,1,0,0,0,0,0,0,0,0,0,0,1,0,31)),
        StaffRow(10, "BANGI BIZ", "Iqmal - AGRONETBIZ Hotline",
            listOf("Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","AL","Biz","Biz","OFF","PH","11AM","OFF","11AM","Biz","Biz","Biz"),
            listOf(2,0,0,0,0,8,2,1,0,1,0,0,0,0,0,0,0,0,0,0,11)),
        StaffRow(11, "BANGI", "Dalilah",
            listOf("AL","OFF","AL","AL","OFF","OFF","AL","7AM","11AM","9AM","PH","11AM","9AM","8AM","9AM","8AM","OFF","OFF","11AM","9AM","7AM","10AM","7AM","OFF","PH","9AM","11AM","9AM","OFF","OFF","11AM"),
            listOf(5,3,2,6,1,8,17,4,0,4,0,0,0,0,0,0,0,0,0,0,29)),
        StaffRow(12, "BANGI", "Zaid",
            listOf("URL","11AM","EL","11AM","OFF","OFF","9AM","7AM","7AM","10AM","11AM","OFF","OFF","9AM","9AM","10AM","9AM","0.5 AL","OFF","OFF","Biz","9AM","7AM","Biz","11AM","OFF","OFF","Biz","9AM","11AM","8AM"),
            listOf(5,3,1,6,2,8,17,1,0,0,0,1,0,0,0,0,0,0,0,0,26)),
        StaffRow(13, "BANGI", "Ahmad Mujahid",
            listOf("11AM","9AM","OFF","9AM","9AM","11AM","9AM","9AM","OFF","OFF","7AM","9AM","11AM","8AM","OFF","OFF","10AM","7AM","11AM","11AM","OFF","RL","9AM","7AM","PH","11AM","9AM","8AM","10AM","OFF","OFF"),
            listOf(6,3,2,8,2,8,21,1,0,0,0,0,0,1,0,0,0,0,0,0,30)),
        StaffRow(15, "HQ", "Wahida",
            listOf("MG","MG","MG","MG","OFF","OFF","AL","AL","AL","AL","AL","OFF","OFF","7AM","11AM","11AM","8AM","Biz","OFF","OFF","11AM","9AM","10AM","11AM","PH","OFF","OFF","7AM","11AM","8AM","7AM"),
            listOf(5,3,2,1,1,8,12,5,0,5,0,0,0,0,0,0,0,0,0,0,25)),
        StaffRow(16, "HQ", "Natasya",
            listOf("10AM","11AM","9AM","7AM","OFF","OFF","URL","11AM","8AM","0.5 AL","AL","OFF","OFF","AL","WFH","10AM","7AM","OFF","11AM","9AM","11AM","OFF","11AM","9AM","PH","OFF","OFF","7AM","8AM","Biz","Biz"),
            listOf(5,3,2,3,2,8,15,2,0,2,0,0,0,0,0,0,0,0,0,0,25)),
        StaffRow(17, "HQ", "Adib",
            listOf("7AM","7AM","OFF","11AM","11AM","9AM","OFF","OFF","11AM","8AM","11AM","9AM","OFF","AL","AL","AL","OFF","10AM","9AM","11AM","OFF","OFF","10AM","8AM","9AM","11AM","9AM","OFF","7AM","AL","AL"),
            listOf(6,3,2,5,2,8,18,5,0,5,0,0,0,0,0,0,0,0,0,0,31)),
        StaffRow(18, "HQ", "Asraff",
            listOf("AL","7AM","10AM","7AM","OFF","OFF","11AM","11AM","9AM","7AM","8AM","OFF","11AM","9AM","OFF","11AM","8AM","AL","OFF","OFF","9AM","10AM","AL","AL","PH","OFF","OFF","AL","AL","11AM","9AM"),
            listOf(5,3,2,4,2,8,16,6,0,6,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(19, "HQ", "Sapira",
            listOf("9AM","8AM","11AM","9AM","OFF","OFF","11AM","9AM","9AM","7AM","11AM","OFF","OFF","7AM","11AM","9AM","7AM","9AM","OFF","OFF","8AM","11AM","9AM","9AM","PH","OFF","OFF","10AM","11AM","9AM","10AM"),
            listOf(6,3,2,9,2,8,22,0,0,0,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(20, "HQ", "Amir Nurdin",
            listOf("9AM","OFF","7AM","11AM","9AM","9AM","10AM","OFF","OFF","11AM","8AM","11AM","9AM","OFF","OFF","7AM","11AM","10AM","11AM","9AM","OFF","9AM","9AM","11AM","PH","OFF","OFF","8AM","7AM","AL","AL"),
            listOf(6,3,2,7,2,8,20,2,0,2,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(21, "HQ", "Faiz",
            listOf("9AM","OFF","MC","8AM","11AM","OFF","9AM","11AM","10AM","7AM","9AM","OFF","OFF","11AM","8AM","7AM","9AM","11AM","OFF","OFF","11AM","9AM","11AM","OFF","PH","9AM","9AM","9AM","9AM","7AM","OFF"),
            listOf(6,3,2,9,1,8,21,1,0,0,0,0,0,0,0,0,0,0,1,0,30)),
        StaffRow(22, "HQ BIZ", "Aziella - AGRONETBIZ Hotline",
            listOf("Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","RL","OFF","OFF","Biz","Biz","Biz","Biz","PH","OFF","OFF","Biz","Biz","Biz","Biz"),
            listOf(0,0,0,0,0,8,0,1,0,0,0,0,0,1,0,0,0,0,0,0,9)),
        StaffRow(23, "HQ", "Adam Muzni",
            listOf("7AM","7AM","9AM","OFF","9AM","11AM","8AM","OFF","OFF","11AM","9AM","9AM","11AM","OFF","OFF","9AM","11AM","9AM","9AM","AL","OFF","OFF","AL","AL","PH","OFF","11AM","9AM","8AM","7AM","9AM"),
            listOf(5,3,2,9,0,8,19,3,0,3,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(24, "HQ", "Sharifah Nadia",
            listOf("11AM","8AM","7AM","OFF","OFF","9AM","11AM","9AM","9AM","OFF","OFF","9AM","11AM","9AM","9AM","OFF","OFF","8AM","9AM","9AM","10AM","7AM","OFF","10AM","11AM","11AM","9AM","7AM","OFF","9AM","11AM"),
            listOf(6,3,2,10,2,8,23,0,0,0,0,0,0,0,0,0,0,0,0,0,31)),
        StaffRow(25, "HQ", "Amir Syahmi",
            listOf("9AM","11AM","9AM","7AM","OFF","OFF","8AM","9AM","10AM","8AM","URL","OFF","OFF","11AM","10AM","7AM","9AM","11AM","OFF","OFF","9AM","11AM","9AM","9AM","PH","OFF","OFF","11AM","11AM","9AM","7AM"),
            listOf(6,3,2,8,2,8,21,0,0,0,0,0,0,0,0,0,0,0,0,0,29)),
        StaffRow(26, "HQ BIZ", "Auni - AGRONETBIZ Hotline",
            listOf("Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","PH","OFF","OFF","Biz","Biz","Biz","Biz"),
            listOf(0,0,0,0,0,8,0,0,0,0,0,0,0,0,0,0,0,0,0,0,8)),
        StaffRow(27, "HQ", "Alif Zikry",
            listOf("URL","AL","AL","AL","OFF","OFF","ML","ML","ML","ML","ML","OFF","OFF","11AM","11AM","9AM","11AM","8AM","OFF","OFF","BL","BL","BL","BL","PH","OFF","OFF","BL","AL","11AM","9AM"),
            listOf(4,0,1,2,0,8,7,14,0,4,5,0,0,0,0,0,5,0,0,0,29)),
        StaffRow(28, "HQ", "Fatin Nadwa",
            listOf("9AM","10AM","11AM","9AM","OFF","9AM","9AM","OFF","8AM","11AM","9AM","OFF","OFF","9AM","8AM","9AM","7AM","9AM","OFF","OFF","9AM","7AM","11AM","11AM","9AM","OFF","OFF","11AM","9AM","10AM","7AM"),
            listOf(5,3,2,11,2,8,23,0,0,0,0,0,0,0,0,0,0,0,0,0,31)),
        StaffRow(29, "HQ", "Batrisyia",
            listOf("MC","OFF","7AM","9AM","11AM","OFF","9AM","11AM","11AM","9AM","OFF","9AM","9AM","7AM","9AM","OFF","OFF","11AM","9AM","11AM","8AM","OFF","OFF","8AM","9AM","9AM","9AM","OFF","7AM","10AM","9AM"),
            listOf(5,3,2,11,1,8,22,1,0,0,0,0,0,0,0,0,0,0,1,0,31))
    )

    val DEFAULT_CCS_TL_ROWS: List<StaffRow> = listOf(
        StaffRow(41, "CCS", "Aliff Khandi",
            listOf("URL","EL","EL","EL","OFF","OFF","11AM","10AM","7AM","9AM","7AM","OFF","OFF","9AM","10AM","9AM","11AM","AL","OFF","OFF","AL","11AM","8AM","7AM","11AM","OFF","OFF","9AM","10AM","9AM","8AM"),
            listOf(4,3,2,5,3,8,17,5,0,2,0,3,0,0,0,0,0,0,0,0,30)),
        StaffRow(42, "CCS", "Syamil",
            listOf("11AM","10AM","9AM","11AM","OFF","OFF","7AM","8AM","9AM","11AM","9AM","OFF","OFF","10AM","7AM","11AM","9AM","7AM","OFF","OFF","11AM","9AM","9AM","10AM","9AM","OFF","OFF","10AM","9AM","8AM","9AM"),
            listOf(5,3,2,9,4,8,23,0,0,0,0,0,0,0,0,0,0,0,0,0,31)),
        StaffRow(43, "CCS", "Amirul Asyraf",
            listOf("7AM","9AM","OFF","8AM","MC","MC","10AM","OFF","OFF","9AM","10AM","11AM","9AM","BL","BL","BL","BL","BL","OFF","OFF","10AM","7AM","OFF","9AM","11AM","9AM","11AM","OFF","OFF","7AM","11AM"),
            listOf(4,3,1,5,3,8,16,7,0,0,5,0,0,0,0,0,0,0,2,0,31)),
        StaffRow(44, "CCS BIZ", "Azwan - AGRONETBIZ Hotline",
            listOf("Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","Biz","OFF","OFF","Biz","Biz","Biz","Biz","PH","OFF","OFF","Biz","Biz","AL","AL"),
            listOf(0,0,0,0,0,8,0,2,0,2,0,0,0,0,0,0,0,0,0,0,10)),
        StaffRow(52, "TL", "Hazim",
            listOf("AL","11AM","9AM","11AM","OFF","OFF","11AM","9AM","9AM","9AM","10AM","OFF","OFF","AL","11AM","9AM","10AM","11AM","OFF","OFF","AL","9AM","11AM","11AM","9AM","OFF","OFF","AL","11AM","9AM","9AM"),
            listOf(8,0,0,9,2,8,19,4,0,4,0,0,0,0,0,0,0,0,0,0,31)),
        StaffRow(53, "TL", "Zaidatul",
            listOf("9AM","OFF","OFF","9AM","11AM","9AM","AL","OFF","OFF","11AM","PH","9AM","11AM","11AM","OFF","OFF","11AM","10AM","9AM","9AM","11AM","OFF","OFF","10AM","11AM","11AM","9AM","AL","AL","AL","AL"),
            listOf(8,0,0,7,2,8,17,5,0,5,0,0,0,0,0,0,0,0,0,0,30)),
        StaffRow(54, "TL", "Mohd Ainol",
            listOf("11AM","9AM","9AM","URL","OFF","OFF","9AM","11AM","11AM","10AM","11AM","OFF","OFF","9AM","9AM","11AM","9AM","9AM","OFF","OFF","9AM","11AM","9AM","9AM","PH","OFF","OFF","9AM","9AM","11AM","11AM"),
            listOf(8,0,0,12,1,8,21,0,0,0,0,0,0,0,0,0,0,0,0,0,29))
    )

    val DEFAULT_FLOOR_MANAGER_ROWS: List<FloorManagerRow> = listOf(
        FloorManagerRow(
            "Floor Manager FULL DAY",
            listOf("Zai","Ainol","Hazim","Zai","Zai","Zai","Ainol","Hazim","Hazim","Hazim","Hazim","Zai","Zai","Ainol","Ainol","Hazim","Ainol","Ainol","Zai","Zai","Ainol","Hazim","Ainol","Ainol","Hazim","Zai","Zai","Ainol","Ainol","Hazim","Hazim")
        ),
        FloorManagerRow("Floor Manager TEMPORARY (9-10am)", List(31) { "" }),
        FloorManagerRow("Floor Manager TEMPORARY (9-11am)", List(31) { "" }),
        FloorManagerRow(
            "Floor Manager TEMPORARY (5-7pm)",
            listOf("Ainol","Hazim","","Hazim","","","Hazim","Ainol","Ainol","Zai","","","","Zai","Hazim","Ainol","Zai","Hazim","","","Zai","Ainol","Hazim","Hazim","Zai","","","","Hazim","Ainol","Ainol")
        ),
        FloorManagerRow(
            "Floor Manager TEMPORARY (6-7pm)",
            listOf("","","","","","","","","","","Ainol","","","","","","","","","","","","","","","","","","","","")
        )
    )

    val DEFAULT_OT_ENTRIES: Map<String, OtEntry> = linkedMapOf(
        // 01/12/2026 (D)
        "D7" to OtEntry("4pm-5pm", 1.0, "Agrobank Mohamad Muzaffar"),
        "D19" to OtEntry("8am-9am", 1.0, "@_sapira"),
        "D25" to OtEntry("8am-9am & 5pm-6pm", 2.0, "Amir Syahmi"),
        "D28" to OtEntry("5pm-7pm", 2.0, "Fatin Nadwa"),
        // 02/12/2026 (E)
        "E25" to OtEntry("8am-11am", 3.0, "Amir Syahmi"),
        "E28" to OtEntry("6pm-7pm", 1.0, "Fatin Nadwa"),
        // 03/12/2026 (F)
        "F25" to OtEntry("8am-9am & 5pm-6pm", 2.0, "Amir Syahmi"),
        "F19" to OtEntry("10am-11am", 1.0, "@_sapira"),
        "F18" to OtEntry("6pm-7pm", 1.0, "Asraff"),
        "F28" to OtEntry("9.30am - 11am", 1.5, "Fatin Nadwa"),
        "F20" to OtEntry("3-4pm", 1.0, "@anb519"),
        // 04/12/2026 (G)
        "G21" to OtEntry("7am-8am", 1.0, "@faiizariffin"),
        "G25" to OtEntry("3pm-4pm", 1.0, "Amir Syahmi"),
        "G19" to OtEntry("8am-9am", 1.0, "@_sapira"),
        "G23" to OtEntry("9am-3:30pm", 6.5, "@adamuznii"),
        // 05/12/2026 (H)
        "H13" to OtEntry("5-6pm", 1.0, "Ahmad Mujahid"),
        // 06/12/2026 (I)
        "I17" to OtEntry("5-7pm", 2.0, "@dibs0"),
        // 07/12/2026 (J)
        "J17" to OtEntry("8.30am - 1.30pm", 5.0, "@dibs0"),
        "J28" to OtEntry("5pm-7pm", 2.0, "Fatin Nadwa"),
        // 08/12/2026 (K)
        "K19" to OtEntry("8am-9am", 1.0, "@_sapira"),
        "K25" to OtEntry("7am-9am & 5pm-6pm", 3.0, "Amir Syahmi"),
        // 09/12/2026 (L)
        "L17" to OtEntry("8.30am-10.30am", 2.0, "@dibs0"),
        "L12" to OtEntry("3pm - 4pm", 1.0, "Zaid"),
        "L19" to OtEntry("8am-9am", 1.0, "@_sapira"),
        "L18" to OtEntry("8am-9am", 1.0, "Asraff"),
        "L25" to OtEntry("8am-10am", 2.0, "Amir Syahmi"),
        "L7" to OtEntry("5-6pm", 1.0, "Agrobank Mohamad Muzaffar"),
        "L24" to OtEntry("5-6pm", 1.0, "Sharifah Nadia"),
        "L28" to OtEntry("7:30-8:00AM & 4PM-7PM", 3.5, "Fatin Nadwa"),
        // 10/12/2026 (M)
        "M7" to OtEntry("5-6pm", 1.0, "Agrobank Mohamad Muzaffar"),
        "M12" to OtEntry("6pm-7pm", 1.0, "Zaid"),
        "M25" to OtEntry("4pm-5pm", 1.0, "Amir Syahmi"),
        // 11/12/2026 (N)
        "N18" to OtEntry("7-8am, 4-5pm", 2.0, "Asraff"),
        "N19" to OtEntry("10am-11am", 1.0, "@_sapira"),
        "N28" to OtEntry("5PM-7PM", 2.0, "Fatin Nadwa")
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

