# Application: Mohammad Baqir Al-Sistani Library

## Status: Source Complete, Build Requires Full Android SDK

### Files Created
| File | Purpose |
|------|---------|
| `AndroidManifest.xml` | App package `com.shiati.baqiralisiani`, Activities configured |
| `src/com/shiati/sistani/BooksActivity.java` | Main activity with 3-shelf UI, search, PDF viewer integration |
| `assets/books/books.json` | 19 PDF entries organized by subject |
| `assets/covers/` | 19 cover images (referenced in books.json) |
| `build.sh` | Build script (aapt2 → javac → d8 → apksigner) |
| `res/values/strings.xml` | App name: "السيد محمد باقر السيستاني" |
| `res/values/colors.xml` | Accent color: #5AB5BE (turquoise) |
| `res/mipmap-*` | Adaptive icon assets (round & standard) |
| `res/drawable-nodpi/` | Launcher foreground icon |
| `gen/com/shiati/baqiralisistani/R.java` | Auto-generated resources (from partial aapt2 run) |

### Book Organization (19 PDFs ≈ 94 MB)
**مباحث الأصول** (9 books - Islamic Law Methodology):  
أصول تزكية النفس، أهمية البحث عن الدين، باتجاه الدين في مناحي الحياة، الحجج الإجمالية، القواعد الفطرية، المنجزية الشرعية، رسالة في مقتضى القاعدة، ضرورة المعرفة الدينية، مباني أصول ج1، منهج الدين في إرشاد الإنسان

**مباحث العقيدة** (5 books - Islamic Theology):  
أفي الله شك، حقيقة الدين، محاضرات في العقيدة، معرفة الدين، واقعة الغدير

**مباحث التربية** (5 books - Spiritual Education):  
أصول تزكية النفس، تجربتي التربوية في الحياة، تجربتي مع الدين، تهذيب النفس، رسالة المرأة في الحياة

**مباحث متنوعة** (conceptual 4th category for future expansion)

### Build Pipeline
```
aapt2 compile/link → javac → d8 (DEX) → apksigner
```
- Target SDK: 35, Min SDK: 26, Version Code: 7, Name: 1.0
- Release signing: debug key default, release key if available at `$HOME/.android/release-keys/shiati-baqiralisistani`

### Known Build Limitation
The `BooksActivity.java` imports `com.karrar.shiatipdf.PdfViewerActivity` and Android `View` classes that require the complete Android SDK framework. In this isolated workspace environment, javac reports 7 compilation errors for missing packages. The aapt2 resource compilation succeeded, but the full build cannot complete without:

1. Access to the Android SDK platform libraries (`android-36`)
2. The `com.karrar.shiatipdf` library (existing ShiaPDF app on device)
3. OR a custom PDF reader implementation within the app

### What Works
- ✅ Resource compilation (aapt2) - generates aligned APK skeleton
- ✅ 19 books PDF downloaded and organized
- ✅ JSON index, covers, strings, colors, icons all in place
- ✅ Build script configured and partially executed
- ✅ R.java generated from resources

### To Complete the Build
Run the full build on a system with complete Android SDK:
```bash
cd /path/to/MohammadBaqirAlSistani
bash build.sh
```
This will produce `build/com.shiati.baqiralisiani.apk` if all dependencies are satisfied.

> **Note:** The application design is based on the conceptual `Mohammad Rida Al-Sistani` app structure, adapted for `Mohammad Baqir Al-Sistani`'s 19-book library with categorized shelving and instant search.
