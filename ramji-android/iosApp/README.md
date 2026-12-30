# نسخه آیفون (هنوز ساخته و آزمایش نشده)

منطق و همه صفحه‌ها در ماژول `shared` است و برای آیفون هم نوشته شده. ساختن برنامه آیفون
به کمپیوتر Mac با Xcode و حساب Apple Developer نیاز دارد:

1. در Xcode یک پروژه iOS App (SwiftUI) بسازید و `RamjiApp.swift` همین پوشه را جای فایل ورودی بگذارید.
2. یک Run Script پیش از Compile Sources اضافه کنید:
   `cd "$SRCROOT/.." && ./gradlew :shared:embedAndSignAppleFrameworkForXcode`
3. در Build Settings: ‏`FRAMEWORK_SEARCH_PATHS = $(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`
   و `OTHER_LDFLAGS = -framework RamjiShared`.

4. در Info ← URL Types یک نشانی با URL Scheme برابر `net.hoshmand.ramji` بسازید (برگشت از ورود گوگل).
5. در Info یک آرایه با کلید `WKAppBoundDomains` و مقدار `ramji.hoshmand.net` بسازید؛ بی آن، صفحه‌های «من» در آیفون بی انترنت باز نمی‌شود.
6. پوشه `snd` همین‌جا (صداهای بازی) را به صورت Folder Reference به برنامه اضافه کنید.

پیش از نشر در App Store: ورود با Apple در کنار ورود با Google، و حذف حساب از داخل برنامه.
