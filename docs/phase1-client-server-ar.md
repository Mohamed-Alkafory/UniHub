# المرحلة 1: Client-Server (الاتصال بين العميل والسيرفر)

المرحلة دي مسؤولة عن سؤال واحد: **إزاى الـ Client يوصل للـ Server وإزاى السيرفر يخدم أكتر من عميل مع بعض؟**
(شكل الرسائل نفسها ـ Codec ـ هو موضوع المرحلة 2.)

## الصورة الكبيرة

```
JavaFX (Controller)
      │  sendAsync(request, onSuccess, onError)         ← الـ UI مش بيستنى
      ▼
ClientNetwork ──(thread خلفي)──► ServerConnection ══ TCP ══► UniversityServer
                                                                │ accept()
                                                                ▼
                                                  Thread Pool ► ClientHandler (واحد لكل عميل)
                                                                │
                                                                ▼
                                                        RequestDispatcher (شغل زميلك)
```

## جهة السيرفر (`server/.../network`)

| الكلاس | شغلته | الفكرة اللى تقولها فى الشرح |
| --- | --- | --- |
| `ServerConfig` | كل إعدادات الشبكة فى مكان واحد (port، عدد الـ threads، مهلة الخمول) | بتتقرا من argument ← environment ← ملف `server.properties` ← القيم الافتراضية. لو القيمة غلط السيرفر بيقف برسالة واضحة. |
| `UniversityServer` | بيفتح `ServerSocket` ويستنى العملاء فى حلقة `accept()` | كل عميل جديد بيتسلّم لـ thread من الـ pool (`ExecutorService`) فمفيش thread جديد لكل اتصال بلا حدود. |
| `ClientHandler` | بيخدم عميل واحد: يقرا request ← يبعته للـ dispatcher ← يكتب response | بيعمل loop لحد ما العميل يفصل أو يسكت أكتر من مهلة الخمول. |
| `ServerMain` | نقطة البداية + قراءة الإعدادات + الإغلاق الآمن (Ctrl+C) | رسالة واضحة لو البورت مشغول. |

### حاجات احترافية اتضافت (وكل واحدة بسيطة)
1. **Idle timeout**: عميل فاتح اتصال وساكت بيتفصل بعد 300 ثانية، عشان ما يحجزش thread للأبد.
2. **Server busy**: لو كل الـ threads مشغولة، العميل الجديد بيستلم رد "Server is busy" بدل ما يفضل معلّق.
3. **Graceful shutdown**: عند الإغلاق السيرفر بيقفل كل اتصالات العملاء (ده اللى بيصحّى الـ threads اللى واقفة فى `read()`) وبعدين يستنى 3 ثوانى.
4. **عدّاد العملاء المتصلين**: `activeClients()` (ينفع تستخدمه فى ميزة "Display currently connected users" البونص).
5. **أى Bug فى الـ handler مبيقفلش الاتصال**: بيرجّع `Internal server error` من غير ما يسرّب stack trace للعميل.
6. **مفيش password فى الـ logs**: بنسجّل اسم العملية بس، مش محتوى الطلب.

## جهة العميل (`client/.../network`)

| الكلاس | شغلته |
| --- | --- |
| `ClientConfig` | host / port / مهلة الاتصال / مهلة الانتظار. من `-D` أو `client.properties` أو الافتراضى. |
| `ServerConnection` | الـ `Socket` الفعلى. بيتصل أول ما تحتاجه، وبيعيد الاتصال تلقائيًا لو اتقطع. |
| `NetworkException` | خطأ شبكة برسالة مفهومة للمستخدم + نوعه: `CANNOT_CONNECT` / `TIMEOUT` / `CONNECTION_LOST`. |
| `ClientNetwork` | الواجهة اللى الـ controllers بتكلمها. بتشغّل الشبكة فى thread خلفى وترجّع النتيجة على thread الـ JavaFX بـ `Platform.runLater`. |

### نقطتين لازم تفهمهم كويس (بيتسألوا عليهم)
- **ليه `sendAsync`؟** لأن لو الـ UI thread استنى رد السيرفر الشاشة هتهنّج. المتطلبات بتقول: *"Do not block the JavaFX application thread"*.
- **ليه الـ retry مرة واحدة؟** السيرفر بيقفل الاتصال الخامل. لو العميل حاول يستخدم اتصال قديم ميت، بيفتح اتصال جديد ويبعت الطلب تانى **مرة واحدة**. الـ **Timeout** مبنعيدوش لأن السيرفر ممكن يكون لسه بينفّذ الطلب (مثلًا تسجيل كورس).

## إزاى تشغّل وتجرّب

```bash
mvn clean install                      # يبنى ويشغّل كل الاختبارات
mvn -pl server exec:java               # السيرفر على بورت 5000
mvn -pl client javafx:run              # العميل (فى terminal تانى)
```

جرّب بنفسك:
- شغّل العميل **من غير** السيرفر ← تظهر رسالة "Cannot connect to the server at localhost:5000...".
- شغّل سيرفرين على نفس البورت ← "Port 5000 is already in use".
- شغّل أكتر من عميل مع بعض وراقب الـ log: كل عميل بياخد `university-worker-N` مختلف.

## الاختبارات اللى اتضافت

| الملف | بيثبت إيه |
| --- | --- |
| `UniversityServerTest` | سيرفر حقيقى على بورت حر: رد على طلب، عدة طلبات على اتصال واحد، **8 عملاء فى نفس اللحظة** (الـ handler بيستنى الباقيين، ولو السيرفر بيخدم واحد واحد الاختبار يفشل)، فصل الخامل، الإغلاق الآمن، رسالة busy، عدّاد العملاء، إعادة تشغيل السيرفر، وفحص الإعدادات. |
| `ServerConnectionTest` | سيرفر وهمى صغير: نجاح، سيرفر مش شغال، timeout، إعادة اتصال تلقائية، سيرفر بيقفل فجأة. |
| `ClientNetworkTest` | الـ callbacks بترجع على thread الـ UI، وإن الاستدعاء بعد `close()` مش بيرمى exception. |

## ملفات اتغيّرت خارج الـ network (للعلم)
- `ServerMain.java` (ملف زميل الـ logic): بقى بيقرا `ServerConfig` وفيه الإغلاق الآمن. شلنا الدالة `newPool` غير المستخدمة.
- `LoginController.java` (ملف زميل الـ GUI): سطر واحد، بقى يعرض رسالة `NetworkException` زى ما هى بدل ما يكرر "Cannot reach the server:".
- `.gitignore`: أضفنا `server.properties`.
