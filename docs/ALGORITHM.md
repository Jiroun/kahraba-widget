<div dir="rtl">

# كيف بيتوقع

الكود كله بملف واحد: [`Predictor.java`](../src/dev/aladdin/kahraba/Predictor.java). ما في AI ولا سيرفر، بس إحصاء بسيط بيشتغل على الموبايل.

## 1. البيانات

كل كبسة بتسجّل **تغيير**: وقت وحالة. الفترة بين تغييرين متعاكسين هي **مدة** وصل أو قطع، ومنها بيتعلّم. الفترات الأطول من 12 ساعة ما بتنحسب، لأنها غالباً نسيان. بس إذا تكررت مرتين من آخر 5 فترات من نفس النوع، بيعتبرها الوضع الجديد وبيتعلّم منها (لحد 36 ساعة). هيك بيتأقلم إذا الكهربا تحسنت أو ساءت. وإذا أكدت الفترة بـ **لسا**، الـ 12 ساعة بتنحسب من آخر تأكيد، فالطويلة المؤكدة بيتعلّم منها فوراً.

إذا حذفت تسجيل من النص، بيضل مكانه **فراغ**، وما بيتعلّم شي من الفترة اللي حواليه.

## 2. ثلاث طرق للتوقع

| الطريقة | الفكرة | بتنفع لما |
|---|---|---|
| **HOURS** | المدة متل الفترات اللي بلّشت بساعة قريبة من هالساعة | الليل غير النهار |
| **CYCLE** | الوسيط لآخر 5 فترات من نفس الحالة | الدورة ثابتة، مثلاً 2 وصل و6 قطع |
| **CLOCK** | نفس ساعات الأيام الماضية | القطع بمواعيد ثابتة كل يوم |

الطريقة الأساسية HOURS بتاخد **وسيط موزون** للمدد السابقة، ووزن كل مدة:

</div>

```
w = (0.01 + exp(−h² / (2 · 2.5²))) · 0.5^(age / 4 days)
```

<div dir="rtl">

حيث `h` الفرق بالساعات بين ساعة بداية هديك الفترة وساعة بداية الفترة الحالية (على دائرة 24 ساعة)، و`age` عمرها. يعني القريب بالساعة والأحدث إله كلمة أكبر.

## 3. مين الأدق؟

البرنامج بيمتحن الطرق التلاتة على آخر 16 تغيير عندك: بيخبّي كل تغيير، وبيتوقعه من اللي قبله بس، وبيقيس الخطأ. بيترك HOURS إذا غيرها أدق بـ 15% على الأقل، على 4 تغييرات أو أكتر.

الوسيط لهالأخطاء هو الرقم اللي بتشوفه (±15 د). يعني هو خطأ مقاس على خطك، مو رقم مخترع.

## 4. إذا مرق الوقت وما سجّلت

- أول شي بيقول "كان المفروض تنقطع".
- بعد مهلة (20 دقيقة على الأقل، وساعة على الأكتر حسب هامش الخطأ) بيفترض إنه صار، وبيكتب "غالباً".
- جوابك **لأ، لسا** بيمدد الفترة الحالية. التوقع الجديد بيجي من الفترات السابقة اللي كانت أطول من هيك. إذا ما في أطول منها، بيزيد قد ما هي متأخرة أصلاً (من نص ساعة لـ 3 ساعات)، فالأسئلة بتتباعد.
- جوابك **إي، صح** بيأكد الحالة، بس ما بيخترع وقت، وما بيتعلّم منه مدة.

## 5. وأنت نايم

انقطاع الشاحن هو انقطاع كهربا، ورجوعه رجوعها. الرفّات الأقصر من 90 ثانية بتنشال، والتغيير اللي صار والموبايل مفتوح بيتعلّم عليه "غير مؤكد"، لأنه ممكن أنت حركت السلك.

**المراقبة الدائمة** لموبايل بيضل على الشاحن: بتسجّل فوراً بدون سؤال. إذا كان الموبايل مطفي وقت التغيير، بيتسجّل الوضع بس، بدون وقت مخترع.

## النتائج على بيانات مصطنعة

هدول من `./test.sh`، على سجلات مولّدة بعشوائية معروفة، **مو قياس على شبكة حقيقية**:

| السيناريو | الخطأ الوسطي |
|---|---|
| 2 وصل و6 قطع، تفاوت 10 دقايق | 7 د |
| 3 وصل و3 قطع، تفاوت 20 دقيقة | 16 د |
| 15% من الكبسات منسية | 7 د |
| ساعات ثابتة غير متساوية | 8 د |
| ليل أطول من النهار، تاني يوم | 17–30 د |
| ليل أطول من النهار، الأيام 3–10 | 15–20 د |
| متلها بتفاوت 45 دقيقة | 45 د |

الخطأ ما بينزل تحت التفاوت الطبيعي للشبكة: إذا القطع نفسه بيتأخر ويبكّر 45 دقيقة، ما في طريقة بتعرف أحسن من هيك بكتير.

</div>

---

# English

All of it is in one file, [`Predictor.java`](../src/dev/aladdin/kahraba/Predictor.java). There is no AI and no server, only simple statistics on the phone.

**Data.** Each tap logs a *change*: a time and a state. The stretch between two opposite changes is a length of supply or of a cut, and that is what it learns from. Stretches over 12 hours are left out as forgotten taps, unless 2 of the last 5 of the same kind were that long: then they are the new normal and are learned from, up to 36 hours. So it adapts if supply gets better or worse. If you confirm a stretch with "still", the 12 hours run from the last confirmation, so a confirmed long stretch is learned at once. An entry deleted from the middle leaves a hole, and nothing is learned from the stretch around it.

**Three ways to guess**

| Way | Idea | Fits |
|---|---|---|
| **HOURS** (default) | As long as past stretches that began at about this hour | Nights unlike days |
| **CYCLE** | The median of the last 5 stretches of this state | A steady cycle, such as 2 on and 6 off |
| **CLOCK** | The same hours as on past days | Cuts at fixed times |

HOURS takes a weighted median of past lengths, with the weight in the formula above: `h` is the distance in hours between the two starting hours on a 24-hour circle, and `age` is how old the stretch is.

**Which one is used.** All three are tested on your last 16 changes. Each change is hidden and guessed only from what came before it. Another way replaces HOURS if its mean error is at least 15% lower on 4 or more changes. The median of these errors is the margin that the widget shows.

**When a change is overdue.** First it says that the change was due. After a grace time of 20 to 60 minutes it assumes the change and marks the state as "probably". Answering "no, still off" extends the current stretch, and the new guess comes from past stretches that lasted longer than this one. With none, it adds as much again as the stretch is already late, from half an hour to 3 hours, so the questions come further and further apart. Answering "yes" confirms the state, but makes up no time and teaches no length.

**Night watch.** Losing the charger is a cut, and getting it back is a return. Flickers under 90 seconds are dropped. A change while the phone was unlocked is marked as unsure, as a hand may have moved the cable. The **always-on watch** is for a phone that stays on its charger: it logs at once and does not ask. If the phone was off when the power changed, only the state is logged, with no made-up time.

**Results.** The table above comes from `./test.sh` on generated logs with known randomness. It is **not** a measurement on a real grid. In order: 2 on 6 off with 10 min of noise, 3 on 3 off with 20 min, 15% of taps missed, uneven fixed hours, longer nights on day 2, longer nights on days 3 to 10, and the same with 45 min of noise. The error cannot fall much below the grid's own irregularity.
