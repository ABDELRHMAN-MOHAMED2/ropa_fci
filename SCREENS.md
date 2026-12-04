# SCREENS — screen → Figma node / flow node mapping

Sources (read-only):

* **Design file** — `https://www.figma.com/design/zeeLCa5TP4S4GXUXoF2aEC/Ropa`
  * Foundations `4-2` · Typography `4-3` · Components `4-4` · Mobile Patterns `4-5`
    · Brand Assets `4-7` · Icon component set `27:85` · User screens `mobile_ui` `109:264`
* **Flows board** — `https://www.figma.com/board/XCn2l0er4BpY5HN8wxxMGM/flows`
  * User `0-1` · Admin `11-3705` · Super Admin `30-343`

Status legend: ✅ implemented (Phases 1–2; User app complete) · ⏳ planned (phase in brackets).

---

## 1. User screens — `mobile_ui` (page `109:264`)

### Flow 1 · Auth — section `109:265`

| # | Screen | Figma node | App destination | Status |
| --- | --- | --- | --- | --- |
| 01 | Splash — البداية | `172:1452` | `nav_graph_auth → fragment_splash` (`SplashFragment`) | ✅ |
| 02 | Onboarding — التعريف | `171:1104` | `nav_graph_auth → onboarding` (after first login) | ✅ |
| 03 | Login — تسجيل الدخول | `171:1141` | `nav_graph_auth → fragment_login` (`LoginFragment`) | ✅ |
| 04 | Sign Up — إنشاء حساب | `171:1193` | `nav_graph_auth → fragment_signup` (`SignupFragment`) | ✅ |
| 05 | Style Survey — استبيان الستايل | `115:411` | `nav_graph_user → style_survey` (personalises the Home feed) | ✅ |
| 05 | Forgot Password — نسيت كلمة المرور | `171:1252` | `nav_graph_auth → fragment_forgot` (`ForgotPasswordFragment`) | ✅ |
| 06 | OTP — رمز التحقق | `171:1282` | `nav_graph_auth → fragment_otp` (`OtpFragment` + `OtpInputView`) | ✅ |
| 07 | New Password — كلمة مرور جديدة | `172:1320` | `nav_graph_auth → fragment_new_password` (`NewPasswordFragment`) | ✅ |

Flow map strip on the canvas: `122:1175`.

### Flow 2 · Home — section `109:266`

| # | Screen | Figma node | App destination | Status |
| --- | --- | --- | --- | --- |
| 08 | Home — الرئيسية | `185:1221` | `nav_graph_user → home` (tab 1 of 5) | ✅ |
| 09 | Listing · By Brand — تصفح بالبراند | `185:1402` | `nav_graph_user → search` (Search tab + filters) | ✅ |
| 10 | Listing · Filters — تصفية النتائج | `185:1496` | `nav_graph_user → search → filters` (bottom sheet) | ✅ |

Flow map: `122:1195`.

### Flow 3 · Product — section `109:267`

| # | Screen | Figma node | App destination | Status |
| --- | --- | --- | --- | --- |
| 11 | Product detail (frame `Html → Body`) | `195:210` | `nav_graph_user → product_detail` | ✅ |
| 12 | AI Try-On — التجربة بالذكاء الاصطناعي | `185:1993` | `nav_graph_user → product → ai_try_on` | ✅ |
| 12 | AI Try-On · Limit Exceeded — انتهت المحاولات | `185:2039` | state of `ai_try_on` (3 attempts/month) | ✅ |

Flow map: `122:1206`.

### Flow 4 · Cart & Checkout — section `109:268`

| # | Screen | Figma node | App destination | Status |
| --- | --- | --- | --- | --- |
| 13 | Cart — السلة | `186:2589` | `nav_graph_user → cart` (tab 3 of 5) | ✅ |
| 13 | Cart · Empty — السلة فارغة | `186:2673` | empty state of `cart` | ✅ |
| 14 | Checkout — إتمام الطلب | `186:2520` | `nav_graph_user → cart → checkout` | ✅ |
| 15 | Order Confirmed — تم تأكيد الطلب | `186:2696` | `checkout → order_confirmed` | ✅ |

Flow map: `122:1214`.

### Flow 5 · Account — section `109:269`

| # | Screen | Figma node | App destination | Status |
| --- | --- | --- | --- | --- |
| 16 | Favorites — المفضلة | `186:3119` | `nav_graph_user → favorites` (tab 4 of 5) | ✅ |
| 16 | Favorites · Empty — المفضلة فارغة | `186:3198` | empty state of `favorites` | ✅ |
| 17 | Compare — مقارنة المنتجات | `186:3242` | `nav_graph_user → compare` (max 3 products) | ✅ |
| 18 | Account — حسابي | `186:3313` | `nav_graph_user → account` (tab 5 of 5) | ✅ |
| 19 | My Orders — طلباتي | `186:3415` | `account → orders` | ✅ |
| 19 | Order Tracking — تتبع الطلب | `186:3451` | `orders → order_tracking` | ✅ |

Flow map: `122:1225`. Component frames used by these screens live in
`186:3627` ("Comounents") and the Components page `4-4`
(`36:2 / 36:78 / 40:139 / 41:145 / 49:303 / 52:366 / 55:476`).

### User screens with no Figma mock (derived from the flows board)

| Screen | Derived from | Status |
| --- | --- | --- |
| Brand profile (contact buttons: WhatsApp / call / Instagram, favorite brand) | flows `0-1` → `Product flow` `4:3142`, `4:3333` (Brand) | ✅ |
| Search (by name / filters) | flows `0-1` → `Home` `2:408`, `2:601`, `2:632` | ✅ |
| Seller policy pages (shipping / returns / privacy) | flows `0-1` → `18:5638` (Admin) + `47:1979` (Super Admin) | ✅ |
| AI style survey result / new style | flows `0-1` → `2:2123`, `2:2155`, `2:1947` | ✅ |

**User bottom navigation (5 tabs)** — flows `0-1` → `Main Flow` `1:965`:
`HOME 2:197` · `Favourite 2:447` · `Cart 2:245` · `Search` · `Account 2:276`.

---

## 2. User flows board — `0-1`

| Section | Node | Key nodes |
| --- | --- | --- |
| Main Flow | `1:965` | NAV `1:997`, HOME `2:197`, Cart `2:245`, Account `2:276`, Favourite `2:447` |
| Login flow | `1:471` | Start `1:472`, Sign Up `1:582`, Sign in `1:612`, Home page `1:737`, invalid make account `1:789`, Forget password `1:863`, Style survey `1:912` |
| Home | `2:307` | Suggested products `2:328`, Search `2:408`, Categories `2:461`, By Style `2:508`, By Brand `2:546`, Women/man `2:567`, filters `2:632`–`2:770`, Add to Cart `2:800` |
| Account Flow | `2:962` | Profile `2:1092`, style and personalize `2:1184`, My orders `2:1257`, Favorites `2:1290`, Reset pass `2:1460` → OTP `2:1585` → New Password `2:1672`, Delete account `2:1497`, AI limit `2:2005`, Track the order `3:2411` |
| billing / Cart | `3:2663` | Cart `3:2664`, Checkout `3:2674`, Card `4:2783`, Cash `4:2811`, Address `4:2874`, Confirm `4:2977`, Out of stock `4:3127`, Ask for review `14:4587` |
| Product flow | `4:3141` | product `4:3142`, photos `4:3247`, price `4:3268`, Stock `4:3286`, Size `4:3333`, reviews `4:3351`, Cart `4:3408`, fav `4:3440`, compare `4:3494`, Search `4:3551`, AI Try `4:3586`, monthly limit `4:3656` |

---

## 3. Admin flows board — `11-3705` (screens derived, same design system) ✅ Phase 3

| Section | Node | Implemented screens / destinations | Key nodes |
| --- | --- | --- | --- |
| Login Flow | `12:3706` | Role-routed auth (`nav_graph_auth` → `nav_graph_admin`) | Login `12:3707`, Reset password `12:3830` |
| Main Flow | `13:3899` | `menu_admin` tabs: Dashboard / Discover / Notifications / Wallet / Account | Home nav `13:3900`, Dashboard `13:3920`, Discover `13:3970`, My account `13:3998`, see other brands `13:4031`, NOTIFICATIONS `13:4239`, Wallet `13:4438` |
| DashBoard | `13:4016` | `admin_dashboard` KPI cards + quick actions, `admin_products`, `admin_requests`, `admin_product_editor`, `admin_orders` (+ status filters), `admin_order_review`, `admin_analysis`, `admin_size_guide`, `policy` (returns) | Dashboard `13:4046`, My products `13:4069`, My Orders `13:4108`, analysis `13:4140`, Size Guide `13:4183`, exchange/returns `13:4215`, payouts `13:4331`, new product request `14:4531`, Stock `14:4627`, pending orders `15:4726`, order review `16:4777`, track in-progress `16:4812`, best sellers `16:4855` |
| Wallet | `13:4438` | `admin_wallet` (net profit `16:4995`, total purchases `16:5046`, latest transactions `18:5087`) | Payouts `13:4331`, net profit `16:4995`, total purchase `16:5046`, latest transactions `18:5087` |
| Account Flow | `18:5122` | `admin_account`, `admin_policies`, brand profile, sign-out / delete-account; reset-password reused from the auth graph | Account `18:5123`, Reset pass `18:5143`, Delete `18:5145`, Brand `18:5529`, Seller Policy Pages `18:5638` |

---

## 4. Super Admin flows board — `30-343` (screens derived) ✅ Phase 4

| Section | Node | Implemented screens / destinations | Key nodes |
| --- | --- | --- | --- |
| Login Flow | `30:345` | Role-routed auth (`nav_graph_auth` → `nav_graph_super_admin`) | Login `30:346`, Reset password `30:352` |
| Main Flow | `30:4564` | `menu_super_admin` tabs: Notifications / Dashboard / Brands / Orders / Account | Home nav `30:4565`, Notification `30:4638`, Dashboard `30:4684`, requests and brands `31:4716`, Orders `31:4754`, Account `31:5385` |
| Dashboard | `35:6784` | `sa_dashboard` (GMV, profit, active/pending brands, AI attempts), `sa_finance`, `sa_catalog`, `sa_ai_usage`, `sa_settings` | Overview `37:6809`, Brands Management `44:591`, Orders & Fulfillment `44:621`, Finance & Payouts `44:651`, AI & Usage `44:645`, Catalog Governance `44:648`, System/Settings `45:839`, KYC `47:1100`, Product Moderation `47:1595`, Admin Roles `47:1786`, Audit Logs `47:1803` |
| Brand Flow | `35:6456` | `sa_brands` (approve / suspend / feature / remove), shared `brand_profile` and `product_detail` | Products `35:6516`, Orders `35:6545`, Reviews `35:6590`, Wallet `35:6670`, Add/Remove product `35:6741`/`35:6727`, Remove brand `35:6755` |
| orders flow | `33:5573` | `sa_orders` (all / active / canceled filters + brand names), `sa_order_detail` (status, carrier, refund overrides), shared `order_tracking` | Orders history `34:5621`, Exchanges/returns/disputes `34:5639`, Override actions `34:5688`, Active orders `34:5816`, Order timeline `35:5913` |
| Request flow | `33:5409` | `sa_requests` (approve / cancel pending brands and products), `sa_add_brand` with demo credentials; Shopify/website branches = data-model ready only | Admin request `33:5462`, Add new brand `34:5776`, Approve `33:5536`, Cancel `33:5512`, Generate credentials `35:6427`, Shopify/website `35:6002`–`35:6333` (out of scope) |
| Account Flow | `47:1911` | `sa_account` (policy pages, settings, sign-out/delete), `sa_settings` (invite admins + revoke) | Account `47:1912`, Edit Policy Pages `47:1979`, Seller/Buyer `47:2168`/`47:2198`, Add admins `47:2276`, invite by e-mail `47:2308` |

---

## 5. Design-system sources → app resources

| Figma | App resource |
| --- | --- |
| Foundations `4-2` | `values/colors.xml` (primitives + semantic light tokens) |
| Typography `4-3` | `values/dimens.xml` (type ramp) + `res/font/inter_*.ttf`, `cairo_*.ttf` + `values-ar/dimens.xml` line-heights |
| Components `4-4` | `values/styles.xml` (`Widget.Ropa.*`, `TextAppearance.Ropa.*`, `Shape.Ropa.*`) + `values-ar/styles.xml` |
| Mobile Patterns `4-5` | `StatefulLayout`, `OtpInputView`, nav graph conventions |
| Icon set `27:85` | `res/drawable/icon_*.xml` (24dp stroke vectors) |
| Brand Assets `4-7` | `res/drawable/logo_*.xml`, launcher icons (A-Folded-R kit, verbatim) |

---

## 6. Cross-cutting (Phase 5) ✅

| Concern | Implementation |
| --- | --- |
| Consent | `data/repository/ConsentRepository` (DataStore, unanswered = no collection); `feature/consent/ConsentDialogFragment` shown once after sign-in and reopened from Account in all three roles (`consent_settings` row) |
| Analytics wrapper | `core/analytics/AnalyticsReporter` — Firebase (reflective, only when `ENABLE_FIREBASE` + `google-services.json`) + Microsoft Clarity (only with `CLARITY_PROJECT_ID`), both gated by consent; anonymous `screen_view` events emitted from `MainActivity` destination changes |
| Local verification | 50-event in-memory log exposed by `recentEvents()`; no PII, order or token data is ever logged |
| Cost | All SDKs used are free tiers; default build has no configured SDK at all |
