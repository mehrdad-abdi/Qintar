# Closed testing

A personal developer account needs **at least 12 testers opted in for 14 days in a row** before it
can apply for production. Google counts opt-ins itself, sees whether testers install and use the
app, and asks afterwards how the test went (how testers were found, how they used it, what they
reported, what changed). Aim for 15–20 testers, so that a few dropping out does not restart the
count.

## Setting it up (once the account is verified)

1. Create a Google Group, for example `qintar-testers@googlegroups.com`, open to anyone with the link
   to join. Testers join the group themselves, so their addresses are never collected by hand.
2. Play Console → Testing → Closed testing → create a track → Testers: add the group's address.
3. Upload the `.aab` and roll out to the track.
4. Copy the track's **opt-in link** (web) and send it with the message below.

What a tester does:

1. Join the Google Group with the Google account used on the phone.
2. Open the opt-in link and tap **Become a tester**.
3. Install Qintar from Google Play via the link on that page. (An APK from GitHub does not count.)
4. Use it a few times a week, and stay opted in for the two weeks.

## Keep notes for the production application

Write down, with dates: who joined (counts only), what testers reported, and each version shipped
during the test with what it fixed. The application asks for exactly this.

Feedback channels to offer: private feedback on the Play page (testers have a "Send feedback" box),
a Telegram or WhatsApp group, or a GitHub issue. Settings → About → Diagnostics can record a problem
on the tester's phone; they save the report and send it if they want to.

## Recruitment message

Ask first where the community's rules require it; many forums allow such posts only in a set thread
or with a moderator's permission.

### English

```
Assalamu alaykum! I've built Qintar, a free Android app that counts the Quran ayahs you read each day and shows the rank your day reached, from the hadith "whoever recites ten ayahs in a night is not written among the heedless…". It has a Quran reader, khatm with a daily goal, bookmarks for your daily wird, recitation, and works offline. No ads, no account, nothing leaves your phone.

Before it can go on Google Play for everyone, Google asks for 12+ people to test it for two weeks. Would you help? You need an Android phone and a Google account:
1. Join the testers' group: https://groups.google.com/g/qintar-testers
2. Open https://play.google.com/apps/testing/io.github.mehrdad_abdi.quranbookmarks and tap "Become a tester"
3. Install Qintar from Google Play from that page, and use it a few times a week for two weeks.

Any feedback, small or big, is welcome, in any language you like: write to the email address shown on the "Become a tester" page, or post in the group. Jazakum Allahu khayran!
```

### فارسی

```
سلام علیکم! «قنطار» را ساخته‌ام؛ برنامه‌ای رایگان برای اندروید که آیه‌هایی را که هر روز می‌خوانید می‌شمارد و نشان می‌دهد امروزتان به کدام رتبه رسیده است، بر اساس این حدیث: «کسی که در یک شب ده آیه بخواند از غافلان نوشته نمی‌شود…». خواندن قرآن، ختم با هدف روزانه، نشان برای وِرد روزانه و پخش تلاوت دارد و بدون اینترنت کار می‌کند. بدون تبلیغ، بدون حساب کاربری، و هیچ اطلاعاتی از گوشی شما بیرون نمی‌رود.

پیش از انتشار عمومی در گوگل‌پلی، گوگل می‌خواهد دست‌کم ۱۲ نفر دو هفته آن را آزمایش کنند. کمکم می‌کنید؟ یک گوشی اندروید و یک حساب گوگل کافی است:
۱. به گروه آزمایش‌کنندگان بپیوندید: https://groups.google.com/g/qintar-testers
۲. این پیوند را باز کنید و «Become a tester» را بزنید: https://play.google.com/apps/testing/io.github.mehrdad_abdi.quranbookmarks
۳. قنطار را از همان صفحه از گوگل‌پلی نصب کنید و دو هفته، هفته‌ای چند بار با آن کار کنید.

هر نظری، کوچک یا بزرگ، ارزشمند است؛ به هر زبانی که راحت‌ترید بنویسید: به نشانی ایمیلی که در صفحهٔ «Become a tester» آمده بفرستید یا در گروه بنویسید. خدا خیرتان بدهد!
```

### العربية

```
السلام عليكم! صنعتُ «قنطار»، تطبيقًا مجانيًا لأندرويد يحسب الآيات التي تقرؤها كل يوم ويُريك الرتبة التي بلغها يومك، استنادًا إلى الحديث: «مَن قرأ عشر آيات في ليلة لم يُكتب من الغافلين…». فيه قارئ للقرآن، وختمة بهدف يومي، وعلامات لوِردك اليومي، وتلاوات مسموعة، ويعمل دون اتصال. بلا إعلانات، بلا حساب، ولا يخرج شيء من هاتفك.

قبل نشره للجميع على Google Play، تطلب Google أن يجرّبه ١٢ شخصًا على الأقل لمدة أسبوعين. هل تساعدني؟ يكفي هاتف أندرويد وحساب Google:
١. انضم إلى مجموعة المختبرين: https://groups.google.com/g/qintar-testers
٢. افتح الرابط واضغط «Become a tester»: https://play.google.com/apps/testing/io.github.mehrdad_abdi.quranbookmarks
٣. ثبّت قنطار من Google Play من تلك الصفحة، واستخدمه بضع مرات في الأسبوع لمدة أسبوعين.

كل ملاحظة، صغيرة أو كبيرة، مرحَّب بها، وبأي لغة تريحك: راسلني على البريد الظاهر في صفحة «Become a tester» أو اكتب في المجموعة. جزاكم الله خيرًا!
```
