package com.huseyindev.framesafe.domain.pro

import com.huseyindev.framesafe.data.session.GameThermalStats
import com.huseyindev.framesafe.data.session.SessionThermalSummary
import java.util.Locale

data class CompetitiveTipItem(
    val id: String,
    val titleTr: String,
    val titleEn: String,
    val detailTr: String,
    val detailEn: String,
    val isFreePreview: Boolean = false
) {
    fun title(lang: String): String = if (lang.lowercase(Locale.ROOT).startsWith("tr")) titleTr else titleEn
    fun detail(lang: String): String = if (lang.lowercase(Locale.ROOT).startsWith("tr")) detailTr else detailEn
}

data class PersonalCoachInsight(
    val bestGameTitle: String,
    val totalMatches: Int,
    val coolestAvgDeltaC: Float?
)

/**
 * 100% phone-safe, anti-cheat-compliant competitive & comfort advisor.
 * Recommends official in-game audio, touch, camera, and thermal-pacing habits
 * without modifying any game files or system memory.
 */
object ProCompetitiveAdvisor {

    fun tipsForGenre(genre: String): List<CompetitiveTipItem> {
        val g = genre.lowercase(Locale.ROOT)
        return when {
            g.contains("battle royale") || g.contains("fps") || g.contains("shooter") -> listOf(
                CompetitiveTipItem(
                    id = "br_audio_3d",
                    titleTr = "3D / Yüksek Ses Konumlaması",
                    titleEn = "3D / High Directional Audio",
                    detailTr = "Oyun içi Ses menüsünde Ultra yerine Yüksek + kablolu/düşük gecikmeli kulaklık seç; ayak sesi netleşir, CPU yükü azalır.",
                    detailEn = "Use High (not Ultra) in-game audio with low-latency headphones for crisp footsteps and lower CPU overhead.",
                    isFreePreview = true
                ),
                CompetitiveTipItem(
                    id = "br_gyro_touch",
                    titleTr = "Jiroskop & Kenar Yanlış Dokunma Koruması",
                    titleEn = "Gyroscope & Edge Mistouch Guard",
                    detailTr = "Nişan alırken istemsiz kenar tıklamalarını önlemek için telefonun oyun çubuğundan kenar dokunma kilidini aç ve jiroskopu 'Sadece Dürbün' ile başlat.",
                    detailEn = "Enable edge touch protection in your phone's native game bar and tune gyroscope starting with Scope-On.",
                    isFreePreview = false
                ),
                CompetitiveTipItem(
                    id = "br_dual_net",
                    titleTr = "5 GHz Wi-Fi & Arka Plan İndirme Kalkanı",
                    titleEn = "5 GHz Wi-Fi & Background Sync Guard",
                    detailTr = "Maç öncesi 5 GHz banda geçip otomatik uygulama güncellemelerini duraklatmak ani ping sıçramalarını ciddi oranda azaltır.",
                    detailEn = "Prefer 5 GHz Wi-Fi and pause store auto-updates before ranked matches to avoid sudden latency spikes.",
                    isFreePreview = false
                ),
                CompetitiveTipItem(
                    id = "br_brightness_curve",
                    titleTr = "Parlaklık %65–75 Termal Sabitleme",
                    titleEn = "65–75% Brightness Thermal Lock",
                    detailTr = "Otomatik parlaklığı kapatıp %70'te sabitlemek OLED panel ısısını düşürür ve 20. dakikadan sonra kare hızı düşüşünü geciktirir.",
                    detailEn = "Locking brightness near 70% with Auto-Brightness off lowers OLED heat and delays mid-match throttling.",
                    isFreePreview = false
                )
            )

            g.contains("moba") -> listOf(
                CompetitiveTipItem(
                    id = "moba_camera_outline",
                    titleTr = "Yüksek Kamera & Anahat Optimizasyonu",
                    titleEn = "High Camera & Outline Tuning",
                    detailTr = "Oyun içi Kamera Yüksekliği: Yüksek seçip Karakter Anahattını kapatmak 5v5 takım savaşlarında görüşü açar ve GPU sıçramasını düşürür.",
                    detailEn = "Set Camera Height to High and disable Character Outlines for wider teamfight vision and steadier GPU pacing.",
                    isFreePreview = true
                ),
                CompetitiveTipItem(
                    id = "moba_skill_wheel",
                    titleTr = "Beceri Hedefleme & Hızlı Tepki",
                    titleEn = "Skill Targeting & Input Precision",
                    detailTr = "Gelişmiş Hedefleme (Minyon/Kule ayrı tuş) ve Beceri Tekerleği Hassasiyeti orta-yüksek seviye, refleks hatalarını azaltır.",
                    detailEn = "Enable Advanced Targeting (Minion/Turret buttons) and medium-high skill-wheel sensitivity for cleaner combos.",
                    isFreePreview = false
                ),
                CompetitiveTipItem(
                    id = "moba_damage_text",
                    titleTr = "Hasar Sayıları & Efekt Yoğunluğu",
                    titleEn = "Damage Numbers & Effect Clarity",
                    detailTr = "Ağır çatışmada ekran karmaşasını ve ısınmayı azaltmak için Hasar Sayılarını sade, Müttefik Efektlerini orta tut.",
                    detailEn = "Keep ally spell effects moderate to preserve visual clarity and frame stability during 5v5 fights.",
                    isFreePreview = false
                ),
                CompetitiveTipItem(
                    id = "moba_net_speed",
                    titleTr = "Ağ Hız Modu Yalnız Stabil Sinyalde",
                    titleEn = "Speed Mode Only on Strong Signal",
                    detailTr = "Oyun içi Ağ Hız Modu zayıf sinyalde modem ısısını artırır; yalnız güçlü Wi-Fi + 4.5G/5G ikilisinde aç.",
                    detailEn = "In-game Network Speed Mode raises modem heat on weak signal; enable it only with strong dual reception.",
                    isFreePreview = false
                )
            )

            else -> listOf(
                CompetitiveTipItem(
                    id = "gen_shader_warm",
                    titleTr = "İlk 2 Dakika Gölgelendirici Isınması",
                    titleEn = "2-Minute Shader Warm-Up",
                    detailTr = "Büyük yama sonrası ilk 1–2 dakika açık dünyada kısa gezinti yapmak gölgelendirici takılmalarını (stutter) azaltır.",
                    detailEn = "After major game patches, roam for 1–2 minutes to let shaders compile smoothly before heavy fights.",
                    isFreePreview = true
                ),
                CompetitiveTipItem(
                    id = "gen_motion_blur",
                    titleTr = "Hareket Bulanıklığı & Bloom Kapalı",
                    titleEn = "Motion Blur & Bloom Off",
                    detailTr = "Bu iki efekt hem görsel netliği düşürür hem GPU bant genişliğini gereksiz doldurarak kasa ısısını artırır.",
                    detailEn = "Turning off Motion Blur and Bloom sharpens visuals while trimming unnecessary GPU heat.",
                    isFreePreview = false
                ),
                CompetitiveTipItem(
                    id = "gen_case_thermal",
                    titleTr = "Uzun Seans Kılıf & Hava Akışı",
                    titleEn = "Long-Session Case & Airflow",
                    detailTr = "30 dakikayı geçen seanslarda kalın silikon kılıfı çıkarmak pasif soğumayı belirgin biçimde iyileştirir.",
                    detailEn = "Removing thick silicone cases during 30+ minute sessions noticeably improves passive heat dissipation.",
                    isFreePreview = false
                ),
                CompetitiveTipItem(
                    id = "gen_storage_headroom",
                    titleTr = "%15+ Boş Depolama Tamponu",
                    titleEn = "15%+ Free Storage Buffer",
                    detailTr = "Yüksek boyutlu harita yüklemelerinde takılmayı önlemek için depolamada en az %15 boş alan bırak.",
                    detailEn = "Keep at least 15% free storage so large map assets stream without micro-stutters.",
                    isFreePreview = false
                )
            )
        }
    }

    fun buildCoachInsight(
        visible: List<SessionThermalSummary>,
        stats: List<GameThermalStats>
    ): PersonalCoachInsight? {
        if (visible.isEmpty() || stats.isEmpty()) return null
        val best = stats.minByOrNull { it.avgDeltaCelsius ?: Float.MAX_VALUE } ?: stats.first()
        return PersonalCoachInsight(
            bestGameTitle = best.gameTitle,
            totalMatches = visible.size,
            coolestAvgDeltaC = best.avgDeltaCelsius
        )
    }
}
