package com.example.signal

import com.example.data.SignalSampleEntity
import kotlin.math.sqrt

object SignalDiagnosisEngine {

    /**
     * Produces an honest Arabic diagnosis using ONLY real device readings and real saved samples.
     */
    fun diagnose(
        reading: LiveSignalReading,
        recentSamples: List<SignalSampleEntity>,
        hasLocationPermission: Boolean,
        hasPhoneStatePermission: Boolean,
    ): DiagnosisResult {
        when (reading.status) {
            ReadingStatus.AIRPLANE_MODE -> {
                return DiagnosisResult(
                    headline = "وضع الطيران مفعّل",
                    reason = "الجهاز مفصول عن أبراج الاتصال حالياً ولذلك لا توجد أي إشارة أو إنترنت خلوي.",
                    nextStep = "أغلق وضع الطيران من شريط الإعدادات السريعة ثم انتظر 10 ثوانٍ لقراءة الإشارة الحقيقية.",
                    severity = DiagnosisSeverity.WARNING,
                    actionLabel = null,
                    actionTarget = DiagnosisActionTarget.NONE,
                )
            }
            ReadingStatus.NO_TELEPHONY -> {
                return DiagnosisResult(
                    headline = "لا توجد خدمة هاتف على هذا الجهاز",
                    reason = "الجهاز لا يحتوي على مودم خلوي أو لا يتيح قراءة إشارة الشريحة.",
                    nextStep = "استخدم التطبيق على هاتف بشريحة اتصال فعّالة لعرض قياسات حقيقية.",
                    severity = DiagnosisSeverity.INFO,
                    actionLabel = null,
                    actionTarget = DiagnosisActionTarget.NONE,
                )
            }
            ReadingStatus.NEEDS_PERMISSION -> {
                return DiagnosisResult(
                    headline = "يلزم منح الإذن لقراءة السبب",
                    reason = "يشترط نظام أندرويد 10+ إذن الموقع لقراءة تفاصيل البرج الحقيقية مثل RSRP وRSRQ وSNR.",
                    nextStep = "امنح إذن الموقع عند الحاجة فقط (التطبيق لا يخزّن موقعك ولا يرسله لأي جهة).",
                    severity = DiagnosisSeverity.INFO,
                    actionLabel = "منح الإذن الآن",
                    actionTarget = DiagnosisActionTarget.GRANT_PERMISSION,
                )
            }
            ReadingStatus.NO_SIGNAL_DATA -> {
                val hint = if (!hasLocationPermission || !hasPhoneStatePermission) {
                    "امنح إذن الموقع وحالة الهاتف ليتمكن أندرويد من إرجاع قراءات الشريحة الفعلية."
                } else {
                    "تأكد أن الشريحة مفعّلة في هذا المنفذ وأنك لست في منطقة معزولة تماماً، ثم أعد المحاولة."
                }
                return DiagnosisResult(
                    headline = "لا تتوفر قراءة حقيقية الآن",
                    reason = "لم يرسل النظام قياسات رقمية لقوة الإشارة في هذه اللحظة.",
                    nextStep = hint,
                    severity = DiagnosisSeverity.INFO,
                    actionLabel = if (!hasLocationPermission || !hasPhoneStatePermission) "منح الإذن" else "دوّر على إشارة",
                    actionTarget = if (!hasLocationPermission || !hasPhoneStatePermission) {
                        DiagnosisActionTarget.GRANT_PERMISSION
                    } else {
                        DiagnosisActionTarget.FIND_SIGNAL
                    },
                )
            }
            ReadingStatus.OK -> Unit
        }

        val rsrp = reading.rsrpDbm
        val rsrq = reading.rsrqDb
        val snr = reading.snrDb
        val stdDev = computeStdDev(recentSamples.takeLast(12).map { it.rsrpDbm })

        // 1. Stuck on 3G / 2G fallback
        if (reading.networkGeneration == NetworkGeneration.GSM_2G ||
            reading.networkGeneration == NetworkGeneration.UMTS_3G
        ) {
            return DiagnosisResult(
                headline = "الهاتف هبط إلى ${reading.networkGeneration.badge}",
                reason = "الانتقال من 4G إلى ${reading.networkGeneration.arabicLabel} يسبب بطئاً واضحاً وتقطيعاً حتى لو بدت الشرطات جيدة.",
                nextStep = "افتح «معلومات الهاتف» واختر LTE only مؤقتاً أثناء تصفح الإنترنت، ولا تنسَ تفعيل تذكير الرجوع إذا كنت تنتظر مكالمة.",
                severity = DiagnosisSeverity.WARNING,
                actionLabel = "تثبيت 4G فقط",
                actionTarget = DiagnosisActionTarget.LOCK_4G,
                supportingMetric = rsrp?.let { "الإشارة الحالية: $it dBm (${reading.networkLabel})" },
            )
        }

        // 2. Very weak coverage (distance / thick walls)
        if (rsrp != null && rsrp <= -112) {
            return DiagnosisResult(
                headline = "الإشارة ضعيفة جداً في مكانك الحالي",
                reason = "قراءة RSRP منخفضة ($rsrp dBm)، غالباً بسبب الجدران السميكة أو البعد عن برج التغطية أو التواجد في طابق سفلي.",
                nextStep = "شغّل «دوّرلي على أقوى إشارة» واقترب من النافذة أو الشرفة لتثبيت أفضل مكان في البيت.",
                severity = DiagnosisSeverity.WARNING,
                actionLabel = "دوّرلي على أقوى إشارة",
                actionTarget = DiagnosisActionTarget.FIND_SIGNAL,
                supportingMetric = "RSRP: $rsrp dBm",
            )
        }

        // 3. Roaming active
        if (reading.isRoaming) {
            return DiagnosisResult(
                headline = "الشريحة على وضع التجوال",
                reason = "الاتصال عبر شبكة أخرى (Roaming) قد يرفع زمن الاستجابة ويخفض جودة البيانات مقارنة بشبكتك الأساسية.",
                nextStep = "تحقق من إعدادات الشريحة وتأكد من اختيار شبكتك المحلية إن كانت متاحة.",
                severity = DiagnosisSeverity.CAUTION,
                actionLabel = "التعليمات",
                actionTarget = DiagnosisActionTarget.OPEN_GUIDE,
                supportingMetric = rsrp?.let { "RSRP: $it dBm" },
            )
        }

        // 4. High interference / tower congestion (decent RSRP, poor RSRQ or SNR)
        val hasPoorQuality = (rsrq != null && rsrq <= -15) || (snr != null && snr <= 0)
        if (hasPoorQuality) {
            val metricText = buildString {
                if (rsrq != null) append("RSRQ: $rsrq dB")
                if (rsrq != null && snr != null) append("  •  ")
                if (snr != null) append("SNR: $snr dB")
            }
            return DiagnosisResult(
                headline = "ازدحام في البرج أو تداخل إشارة",
                reason = "قوة الإشارة وحدها مقبولة${rsrp?.let { " ($it dBm)" } ?: ""}، لكن جودة القناة منخفضة — وهذا يحدث غالباً وقت الذروة أو بسبب تداخل الأبراج.",
                nextStep = "جرّب غرفة أخرى من شاشة «الأماكن» أو التبديل لوضع الطيران 10 ثوانٍ ثم إغلاقه لإعادة الربط بقطاع أقل ازدحاماً.",
                severity = DiagnosisSeverity.CAUTION,
                actionLabel = "مقارنة الأماكن",
                actionTarget = DiagnosisActionTarget.OPEN_PLACES,
                supportingMetric = metricText,
            )
        }

        // 5. Unstable / fluctuating signal from real recent history
        if (recentSamples.size >= 4 && stdDev != null && stdDev >= 6.5) {
            return DiagnosisResult(
                headline = "الإشارة متذبذبة وغير مستقرة",
                reason = "التغير بين آخر ${recentSamples.takeLast(12).size} قراءات حقيقية مرتفع، ما يجعل الهاتف يتنقل بين أبراج أو ترددات مختلفة.",
                nextStep = "استخدم شاشة «الأماكن» لاختيار غرفة أكثر ثباتاً أو ثبّت 4G فقط لمنع الهبوط المتكرر إلى 3G.",
                severity = DiagnosisSeverity.CAUTION,
                actionLabel = "تثبيت 4G فقط",
                actionTarget = DiagnosisActionTarget.LOCK_4G,
                supportingMetric = "تذبذب القياس: ±${"%.1f".format(stdDev)} dB",
            )
        }

        // 6. Moderate coverage
        if (rsrp != null && rsrp in -111..-100) {
            return DiagnosisResult(
                headline = "التغطية متوسطة ويمكن تحسينها",
                reason = "القراءة الحالية ($rsrp dBm) تعمل للتصفح العادي، لكنها قد تتأثر عند التحميل أو المكالمات المرئية.",
                nextStep = "تحرّك خطوات نحو نافذة مفتوحة أثناء تشغيل «دوّرلي على أقوى إشارة» وسجّل الغرف لمقارنتها.",
                severity = DiagnosisSeverity.CAUTION,
                actionLabel = "دوّرلي على أقوى إشارة",
                actionTarget = DiagnosisActionTarget.FIND_SIGNAL,
                supportingMetric = "RSRP: $rsrp dBm",
            )
        }

        // 7. Healthy signal!
        return DiagnosisResult(
            headline = "إشارتك قوية ومستقرة حالياً",
            reason = "القراءات الحقيقية لا تُظهر ضعف تغطية أو تداخلاً حاداً. إن كان النت بطيئاً رغم ذلك، فالسبب غالباً ضغط على الخادم أو استهلاك باقة البيانات.",
            nextStep = "احفظ هذا المكان في شاشة «الأماكن» ليكون مرجعك وقت الحاجة لإشارة ممتازة.",
            severity = DiagnosisSeverity.GOOD,
            actionLabel = "حفظ في الأماكن",
            actionTarget = DiagnosisActionTarget.OPEN_PLACES,
            supportingMetric = rsrp?.let { "RSRP: $it dBm" },
        )
    }

    fun computeStdDev(values: List<Int>): Double? {
        if (values.size < 2) return null
        val mean = values.average()
        val variance = values.map { (it - mean) * (it - mean) }.average()
        return sqrt(variance)
    }
}
