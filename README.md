# אפליקציית סורק מלאי ועדכון ברקודים (RTL / עברית)
## Inventory Scanner & Barcode Updater Android Application


אפליקציית Android ייעודית ומודרנית בעברית מלאה (תמיכה מלאה ב-RTL) לניהול ספירת מלאי, סריקת ברקודים ומספרים סידוריים לעמודת **טבוע**, וייצוא קובץ CSV מעודכן.

---

### 📋 סכמת ה-CSV (מבנה העמודות המדויק)
האפליקציה תומכת ומייצאת בדיוק לפי סדר 6 העמודות הבאות:
1. **מחסן** (Warehouse Code)
2. **תאור מחסן** (Warehouse Description)
3. **תעודה** (Document / Voucher Number)
4. **תאור פריט** (Item Description)
5. **טבוע** (Barcode / Serial Number - עמודת היעד לעדכון)
6. **כתובת** (Bin Location / Shelf Address)

---

### ✨ תכונות מרכזיות (Core Features)

1. **ייבוא קובץ CSV חכם (CSV Import)**:
   - בחירת קובץ ישירות מאחסון המכשיר באמצעות Storage Access Framework (SAF).
   - **זיהוי מפריד אוטומטי**: מזהה אוטומטית פסיק (`,`) או נקודה-פסיק (`;`).
   - תמיכה מלאה ב-**UTF-8** וב-**UTF-8 עם BOM** (`\uFEFF`) המונע שיבושי גופנים (ג'יבריש) בעברית.
   - שימור קפדני של סדר השורות המקורי (`rowIndex`) וכל ערכי העמודות.

2. **רשימת פריטים, סינון וחיפוש (Item List & Filtering)**:
   - כרטיס פריט מפורט בעיצוב RTL המציג: תאור פריט, תעודה, מחסן, תאור מחסן, כתובת וסטטוס עדכון.
   - **סרגל חיפוש דינמי**: חיפוש מהיר לפי שם פריט, מספר תעודה, כתובת, מחסן, תיאור מחסן או ערך ברקוד.
   - **לשוניות סינון (Filter Chips)**:
     - **הכל**: הצגת כלל פריטי הקובץ עם ספירת שורות.
     - **ממתינים לסריקה**: פריטים בהם עמודת טבוע ריקה.
     - **הושלמו**: פריטים בהם עמודת טבוע עודכנה.
   - **כרטיס סיכום התקדמות (Session Summary)**: מונה סה"כ פריטים, הושלמו, ממתינים, ואחוז התקדמות כולל פס התקדמות ויזואלי.

3. **עדכון פריט – סריקת ברקוד והזנה ידנית (Barcode Scanning & Manual Entry)**:
   - לחיצה על פריט פותחת מסך עדכון תחתון (Bottom Sheet).
   - **סורק ברקוד מהיר מבוסס CameraX ו-Google ML Kit**:
     - תמיכה בכל פורמטי הברקודים הנפוצים (Code 128, Code 39, EAN-13, EAN-8, QR Code, Data Matrix, UPC-A, UPC-E ועוד).
     - חיווי קולי (Beep) ורטט (Haptic Feedback) בסריקה מוצלחת.
     - כפתור הדלקה/כיבוי פנס (Flashlight/Torch).
     - מסגרת כיוון (Viewfinder) ויזואלית.
   - שדה הזנה ועריכה ידנית עם כפתור ניקוי.
   - **מעבר מהיר בין פריטים**: כפתורי "הבא" ו"הקודם" ומצב "מעבר אוטומטי לפריט הבא לאחר סריקה" לעבודה רציפה במחסן ללא צורך לחזור לרשימה הראשית.

4. **שמירת מצב מקומית ועבודה מרובת הפעלות (Room State Persistence)**:
   - כל הנתונים, הפריטים וההתקדמות נשמרים אוטומטית במסד נתונים מקומי SQLite/Room.
   - סגירת האפליקציה, הפעלה מחדש או כיבוי המכשיר אינם מאבדים נתונים – האפליקציה נפתחת ישירות לסשן הפעיל.
   - תמיכה בהתחלת קובץ חדש / איפוס נתונים עם דיאלוג אישור בעברית למניעת מחיקה בטעות.

5. **ייצוא ושיתוף (Export & Share)**:
   - ייצוא קובץ CSV חדש בשם: `inventory_updated_YYYYMMDD_HHMM.csv`.
   - כתיבה עם **UTF-8 BOM** (`0xEF, 0xBB, 0xBF`), המבטיחה פתיחה תקינה מיידית ב-Microsoft Excel בעברית וללא שיבושים במערכות ERP (כגון פריוריטי, סאפ, חשבשבת).
   - **שמירה ישירה במכשיר**: בחירת מיקום שמירה באמצעות מנהל הקבצים (Downloads/Drive).
   - **שיתוף במייל / WhatsApp / אפליקציות**: שיתוף ישיר באמצעות `FileProvider` ו-`ACTION_SEND`.

---

### 📁 מבנה הפרויקט (Project Architecture)

```
InventoryScannerApp/
├── app/
│   ├── build.gradle.kts                   # תלויות Jetpack Compose, CameraX, ML Kit, Room
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml        # הרשאות מצלמה, רטט, FileProvider, RTL
│       │   ├── java/com/inventory/scanner/
│       │   │   ├── InventoryApplication.kt# מחלקת Application וספקי Room/Repository
│       │   │   ├── MainActivity.kt        # Activity ראשי עם הפעלת ה-Compose Theme
│       │   │   ├── data/
│       │   │   │   ├── model/
│       │   │   │   │   ├── InventoryItem.kt     # מודל שורת פריט (6 עמודות)
│       │   │   │   │   └── SessionModels.kt     # מודלי סשן, תוצאות ייבוא/ייצוא
│       │   │   │   ├── local/
│       │   │   │   │   ├── Entities.kt          # ישויות Room (סשן, פריטים)
│       │   │   │   │   ├── InventoryDao.kt      # שאילתות מסד נתונים וטרנזקציות
│       │   │   │   │   └── InventoryDatabase.kt # מופע Room Database
│       │   │   │   ├── csv/
│       │   │   │   │   ├── CsvParser.kt         # מפענח CSV עם זיהוי מפריד ו-BOM
│       │   │   │   │   └── CsvExporter.kt       # מייצא CSV עם UTF-8 BOM
│       │   │   │   └── repository/
│       │   │   │       └── InventoryRepository.kt # שכבת Repository
│       │   │   ├── ui/
│       │   │   │   ├── theme/
│       │   │   │   │   ├── Color.kt             # פלטת צבעים למחסן ולוגיסטיקה
│       │   │   │   │   ├── Type.kt              # הגדרות טיפוגרפיה
│       │   │   │   │   └── Theme.kt             # ערכת נושא RTL מובנית
│       │   │   │   ├── components/
│       │   │   │   │   ├── CameraBarcodeScanner.kt   # רכיב מצלמה CameraX + ML Kit
│       │   │   │   │   ├── ItemCard.kt               # כרטיס פריט מעוצב בעברית
│       │   │   │   │   ├── ItemUpdateBottomSheet.kt   # מסך עדכון ברקוד תחתון
│       │   │   │   │   ├── SessionSummaryCard.kt     # כרטיס סיכום התקדמות
│       │   │   │   │   └── ConfirmationDialog.kt     # דיאלוגי אישור
│       │   │   │   └── screens/
│       │   │   │       ├── InventoryScreen.kt        # מסך ראשי, סרגל חיפוש, טאבים
│       │   │   │       └── InventoryViewModel.kt     # ניהול מצב StateFlow
│       │   │   └── util/
│       │   │       └── SoundFeedback.kt          # צליל Beep ורטט בסריקה
│       │   └── res/
│       │       ├── values/
│       │       │   ├── strings.xml               # כלל מחרוזות הטקסט בעברית
│       │       │   ├── colors.xml
│       │       │   └── themes.xml
│       │       └── xml/
│       │           └── file_paths.xml            # נתיבי שיתוף עבור FileProvider
│       └── test/
│           └── java/com/inventory/scanner/
│               ├── CsvParserTest.kt              # בדיקות יחידה לפענוח CSV
│               └── CsvExporterTest.kt            # בדיקות יחידה לייצוא ו-BOM
├── sample_data/
│   ├── sample_inventory_comma.csv               # קובץ דוגמה עם מפריד פסיק
│   ├── sample_inventory_semicolon.csv           # קובץ דוגמה עם מפריד נקודה-פסיק
│   └── sample_inventory_with_bom.csv            # קובץ דוגמה בקידוד UTF-8 BOM
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

---

### 🚀 הוראות פתיחה, בנייה והרצה ב-Android Studio

1. **פתיחת הפרויקט**:
   - פתח את **Android Studio**.
   - בחר באפשרות **Open** ונווט אל התיקייה:
     `C:\Users\davide\.gemini\antigravity\scratch\InventoryScannerApp`
   - לחץ על **OK**.
2. **סנכרון Gradle**:
   - המתן לסנכרון הפרויקט מול ה-Gradle Wrapper.
3. **הרצה על מכשיר או אמולטור**:
   - חבר מכשיר Android פיזי עם מצלמה או פתח אמולטור עם מצלמה וירטואלית.
   - לחץ על כפתור ה-**Run** (משולש ירוק) או `Shift + F10`.
4. **טעינת קובץ לבדיקה**:
   - העבר את אחד הקבצים מתיקיית `sample_data/` למכשיר (או הורידו דרך Drive/מייל).
   - לחץ על כפתור **"בחר קובץ CSV מהמכשיר"** ובחר בקובץ.
   - כל הפריטים יוצגו מיידית ברשימה בעברית ומוכנים לסריקה!
