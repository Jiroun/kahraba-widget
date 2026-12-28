# Changelog

## 1.11 (2026-12-28)

<div dir="rtl">

- **حذف تسجيل من النص صار يترك فراغ.** قبل، إذا حذفت قطع ووصل ورا بعض، كانت الفترات اللي حواليهم تندمج بفترة وحدة طويلة وغلط. إذا رجعت كتبت الوقت الصح، بيتعبّى الفراغ.
- **حد 12 ساعة بيتعدّل لحاله.** أي وصل أو قطع أطول من 12 ساعة بينحسب نسيان وما بيتعلّم منه (كان 36 ساعة). إذا تكرر مرتين من آخر 5 فترات من نفس النوع، بيصير يتعلّم منه، وبيرجع لـ 12 لما يوقف. الوصل والقطع كل واحد لحاله.
- **رجعت المراقبة الدائمة بدون سؤال**، لموبايل بيضل على الشاحن. هلأ زر واحد بيشغّلها وبيوقفها. قبل، كان خيار ما بيشتغل إلا إذا شغّلت مراقبة النوم كمان.
- بالمراقبة الدائمة، إذا تغيّرت الكهربا والموبايل مطفي، بيتسجّل الوضع بدون ما ينخترع وقت للتغيير.
- 15 اختبار جديد.

</div>

- **Deleting an entry from the middle leaves a hole.** Before, deleting a cut and the return after it merged the stretches around them into one long false one. Typing the right time fills the hole.
- **A 12-hour limit that adapts.** A stretch of supply or of a cut over 12 hours counts as a forgotten tap and teaches nothing (it was 36 hours). Once 2 of the last 5 of its kind are that long, they are learned from, and the limit returns when they stop. Supply and cuts are judged apart.
- **The always-on watch is back**, for a phone that stays on its charger. One button now starts and stops it. Before, it was an option that did nothing until the night watch was started too.
- With the always-on watch, a change while the phone was off is logged as a state, with no made-up time.
- 15 new tests.

## Earlier / قبل

- **1.10** First public version. Removed the option that logged without asking. / أول نسخة عامة. انشال خيار التسجيل بدون سؤال.
- **1.9** The default line name is now general. / اسم الخط صار عام.
- **1.8** Tells nights from days. / بيفرّق بين الليل والنهار.
- **1.7** The time left in words, with more punctual updates. / الوقت الباقي بالكتابة، وتحديث أدق.
- **1.4** Shows since when, with a running clock. Times can be corrected. / من ايمت إجت، وتعديل الوقت.
- **1.3** Answers to a guess: yes, or no. / الجواب على التوقع.
- **1.2** Night watch by the charger. / المراقبة وأنت نايم.
- **1.1** Sharing and importing logs. / مشاركة واستيراد التسجيلات.
- **1.0** The widget and the forecast. / الودجت والتوقع.
