# مصاريفي — بناء APK عبر GitHub Actions

ارفع محتويات هذا المشروع إلى مستودع GitHub. سير العمل الموجود في `.github/workflows/build-apk.yml` سيبني التطبيق تلقائيًا عند الدفع إلى `main` أو `master`، ويمكن تشغيله يدويًا من تبويب **Actions**.

بعد نجاح البناء، نزّل الـ artifact باسم **masareefi-debug-apk** من صفحة تشغيل Workflow. فك ضغطه للحصول على `app-debug.apk`.

للتعليمات العربية خطوة بخطوة، افتح `GITHUB_BUILD_AR.txt`.
