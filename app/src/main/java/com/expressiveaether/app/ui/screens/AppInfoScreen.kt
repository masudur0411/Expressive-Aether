package com.expressiveaether.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.expressiveaether.app.data.WeatherBackgroundUpdateManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.expressiveaether.app.BuildConfig
import com.expressiveaether.app.data.*
import com.expressiveaether.app.theme.AccentColorMode
import com.expressiveaether.app.theme.ExpressiveWeatherTheme
import com.expressiveaether.app.theme.LocalDarkTheme
import com.expressiveaether.app.theme.MaterialYouHarmonizer
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.components.AppUpdateFlow
import com.expressiveaether.app.ui.components.BentoCardType
import com.expressiveaether.app.ui.components.MoonPhaseDisc
import com.expressiveaether.app.ui.haptics.ExpressiveHapticPattern
import com.expressiveaether.app.ui.haptics.LocalExpressiveHaptics
import kotlinx.coroutines.launch

/**
 * 完全に別画面として表示される「アプリ情報」ページ
 * 余計なもの（パッケージ名やデザイン仕様など）は一切入れず、
 * アプリ名 (Expressive Aether)、ロゴ、バージョン名のみを表示
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppInfoScreen(
    versionName: String,
    versionCode: String = "",
    appIconBitmap: ImageBitmap?,
    language: AppLanguage,
    isDebugUnlocked: Boolean = false,
    onUnlockDebug: () -> Unit = {},
    onLockDebug: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    embeddedInPane: Boolean = false
) {
    val context = LocalContext.current
    val expressHaptics = LocalExpressiveHaptics.current
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTimestamp by remember { mutableLongStateOf(0L) }
    var statusToast by remember { mutableStateOf<Toast?>(null) }
    var updateCheckSignal by remember { mutableIntStateOf(0) }
    var showDataSourcesDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val strings = language.strings

    DisposableEffect(Unit) {
        onDispose {
            statusToast?.cancel()
        }
    }

    val appInfoTitle = when (language) {
        AppLanguage.JAPANESE -> "アプリ情報"
        AppLanguage.SIMPLIFIED_CHINESE -> "应用信息"
        AppLanguage.TRADITIONAL_CHINESE -> "應用資訊"
        AppLanguage.KOREAN -> "앱 정보"
        AppLanguage.ENGLISH -> "App Info"
        AppLanguage.SPANISH -> "Información de la app"
        AppLanguage.FRENCH -> "À propos de l'appli"
        AppLanguage.PORTUGUESE -> "Sobre o app"
        AppLanguage.RUSSIAN -> "О приложении"
        AppLanguage.VIETNAMESE -> "Thông tin ứng dụng"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = if (embeddedInPane) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (embeddedInPane) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = appInfoTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                    }
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            } else {
                TopAppBar(
                    title = {
                        Text(
                            text = appInfoTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.surface,
                        scrolledContainerColor = colorScheme.surfaceContainer
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
        },
        containerColor = colorScheme.surface
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 20.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            // 1. ロゴ (アプリアイコン)
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = "Expressive Aether",
                        modifier = Modifier.size(96.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. アプリ名
            Text(
                text = "Expressive Aether",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(36.dp))

            // 3. バージョン名 & 4. ビルド番号 のカードグループ
            Android15CardGroup {
                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "バージョン名"
                        AppLanguage.SIMPLIFIED_CHINESE -> "版本名称"
                        AppLanguage.TRADITIONAL_CHINESE -> "版本名稱"
                        AppLanguage.KOREAN -> "버전명"
                        AppLanguage.ENGLISH -> "Version Name"
                        AppLanguage.SPANISH -> "Versión"
                        AppLanguage.FRENCH -> "Version"
                        AppLanguage.PORTUGUESE -> "Versão"
                        AppLanguage.RUSSIAN -> "Версия"
                        AppLanguage.VIETNAMESE -> "Phiên bản"
                    },
                    subtitle = versionName,
                    icon = Icons.Rounded.Sell,
                    iconBackgroundColor = colorScheme.primaryContainer,
                    iconTintColor = colorScheme.onPrimaryContainer,
                    position = ConnectedCardPosition.Top,
                    trailing = {
                        ExpressiveValueBadge(versionName)
                    },
                    onClick = {
                        if (isDebugUnlocked) {
                            statusToast?.cancel()
                            statusToast = Toast.makeText(
                                context,
                                when (language) {
                                    AppLanguage.JAPANESE -> "デバッグ設定は既に有効です"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "调试设置已处于启用状态"
                                    AppLanguage.TRADITIONAL_CHINESE -> "偵錯設定已處於啟用狀態"
                                    AppLanguage.KOREAN -> "디버그 설정이 이미 활성화되어 있습니다"
                                    AppLanguage.ENGLISH -> "Debug settings are already enabled"
                                    AppLanguage.SPANISH -> "Los ajustes de depuración ya están activados"
                                    AppLanguage.FRENCH -> "Les paramètres de débogage sont déjà activés"
                                    AppLanguage.PORTUGUESE -> "As configurações de depuração já estão ativadas"
                                    AppLanguage.RUSSIAN -> "Настройки отладки уже включены"
                                    AppLanguage.VIETNAMESE -> "Cài đặt gỡ lỗi đã được bật sẵn"
                                },
                                Toast.LENGTH_SHORT
                            ).apply { show() }
                        } else {
                            val now = System.currentTimeMillis()
                            // 連続タップ判定: 前回のタップから 500ms 以内なら連続、それを超えたら1回目にリセット
                            if (now - lastTapTimestamp > 500L) {
                                tapCount = 1
                            } else {
                                tapCount++
                            }
                            lastTapTimestamp = now

                            expressHaptics.play(ExpressiveHapticPattern.SCRUB_TICK, bypassThrottle = true)

                            if (tapCount >= 7) {
                                onUnlockDebug()
                                statusToast?.cancel()
                                statusToast = Toast.makeText(
                                    context,
                                    when (language) {
                                        AppLanguage.JAPANESE -> "デバッグ設定が有効になりました！"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "已启用调试设置！"
                                        AppLanguage.TRADITIONAL_CHINESE -> "已啟用偵錯設定！"
                                        AppLanguage.KOREAN -> "디버그 설정이 활성화되었습니다!"
                                        AppLanguage.ENGLISH -> "Debug settings are now enabled!"
                                        AppLanguage.SPANISH -> "¡Ajustes de depuración activados!"
                                        AppLanguage.FRENCH -> "Paramètres de débogage activés !"
                                        AppLanguage.PORTUGUESE -> "Configurações de depuração ativadas!"
                                        AppLanguage.RUSSIAN -> "Настройки отладки включены!"
                                        AppLanguage.VIETNAMESE -> "Đã bật cài đặt gỡ lỗi!"
                                    },
                                    Toast.LENGTH_SHORT
                                ).apply { show() }
                                expressHaptics.play(ExpressiveHapticPattern.CELEBRATE_UNLOCK, bypassThrottle = true)
                                tapCount = 0
                                lastTapTimestamp = 0L
                            } else if (tapCount >= 3) {
                                val remaining = 7 - tapCount
                                statusToast?.cancel()
                                statusToast = Toast.makeText(
                                    context,
                                    when (language) {
                                        AppLanguage.JAPANESE -> "デバッグ設定が有効になるまであと ${remaining} 回タップしてください"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "还需连续点击 ${remaining} 次即可开启调试设置"
                                        AppLanguage.TRADITIONAL_CHINESE -> "還需連續點擊 ${remaining} 次即可開啟偵錯設定"
                                        AppLanguage.KOREAN -> "디버그 설정을 활성화하려면 ${remaining}번 더 연속으로 탭하세요"
                                        AppLanguage.ENGLISH -> "Tap $remaining more times in rapid succession"
                                        AppLanguage.SPANISH -> "Toca $remaining veces más seguidas"
                                        AppLanguage.FRENCH -> "Appuyez encore $remaining fois rapidement"
                                        AppLanguage.PORTUGUESE -> "Toque mais $remaining vezes rapidamente"
                                        AppLanguage.RUSSIAN -> "Нажмите ещё $remaining раз(а) подряд"
                                        AppLanguage.VIETNAMESE -> "Chạm nhanh thêm $remaining lần nữa để bật cài đặt gỡ lỗi"
                                    },
                                    Toast.LENGTH_SHORT
                                ).apply { show() }
                            }
                        }
                    }
                )


                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "データソースと帰属表記 (クレジット)"
                        AppLanguage.SIMPLIFIED_CHINESE -> "数据来源与致谢 (版权声明)"
                        AppLanguage.TRADITIONAL_CHINESE -> "資料來源與致謝 (版權聲明)"
                        AppLanguage.KOREAN -> "데이터 출처 및 크레딧"
                        AppLanguage.ENGLISH -> "Data Sources & Credits"
                        AppLanguage.SPANISH -> "Fuentes de datos y créditos"
                        AppLanguage.FRENCH -> "Sources de données et crédits"
                        AppLanguage.PORTUGUESE -> "Fontes de dados e créditos"
                        AppLanguage.RUSSIAN -> "Источники данных и авторы"
                        AppLanguage.VIETNAMESE -> "Nguồn dữ liệu & ghi nhận"
                    },
                    subtitle = when (language) {
                        AppLanguage.JAPANESE -> "気象庁、Open-Meteo、NOAA、MeteoAlarm、国土地理院 ほか"
                        AppLanguage.SIMPLIFIED_CHINESE -> "日本气象厅、Open-Meteo、NOAA、MeteoAlarm 等"
                        AppLanguage.TRADITIONAL_CHINESE -> "日本氣象廳、Open-Meteo、NOAA、MeteoAlarm 等"
                        AppLanguage.KOREAN -> "일본 기상청(JMA), Open-Meteo, NOAA, MeteoAlarm, 국토지리원 등"
                        AppLanguage.ENGLISH -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, etc."
                        AppLanguage.SPANISH -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, etc."
                        AppLanguage.FRENCH -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, etc."
                        AppLanguage.PORTUGUESE -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, etc."
                        AppLanguage.RUSSIAN -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI и др."
                        AppLanguage.VIETNAMESE -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, v.v."
                    },
                    icon = Icons.Rounded.Public,
                    iconBackgroundColor = colorScheme.tertiaryContainer,
                    iconTintColor = colorScheme.onTertiaryContainer,
                    position = ConnectedCardPosition.Middle,
                    onClick = { showDataSourcesDialog = true }
                )

                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "プライバシーポリシー"
                        AppLanguage.SIMPLIFIED_CHINESE -> "隐私政策"
                        AppLanguage.TRADITIONAL_CHINESE -> "隱私權政策"
                        AppLanguage.KOREAN -> "개인정보 처리방침"
                        AppLanguage.ENGLISH -> "Privacy Policy"
                        AppLanguage.SPANISH -> "Política de privacidad"
                        AppLanguage.FRENCH -> "Politique de confidentialité"
                        AppLanguage.PORTUGUESE -> "Política de privacidade"
                        AppLanguage.RUSSIAN -> "Политика конфиденциальности"
                        AppLanguage.VIETNAMESE -> "Chính sách quyền riêng tư"
                    },
                    subtitle = when (language) {
                        AppLanguage.JAPANESE -> "位置情報・データ送信先・端末内保存の取り扱い"
                        AppLanguage.SIMPLIFIED_CHINESE -> "位置信息、数据接口与本地存储说明"
                        AppLanguage.TRADITIONAL_CHINESE -> "位置資訊、資料介面與本機儲存說明"
                        AppLanguage.KOREAN -> "위치 정보, 데이터 전송 대상 및 기기 내 저장 안내"
                        AppLanguage.ENGLISH -> "How location, API requests, and on-device data are handled"
                        AppLanguage.SPANISH -> "Cómo se gestionan la ubicación, las API y los datos locales"
                        AppLanguage.FRENCH -> "Gestion de la position, des requêtes API et des données locales"
                        AppLanguage.PORTUGUESE -> "Como localização, solicitações de API e dados locais são tratados"
                        AppLanguage.RUSSIAN -> "Как обрабатываются геолокация, запросы API и локальные данные"
                        AppLanguage.VIETNAMESE -> "Cách xử lý vị trí, yêu cầu API và dữ liệu trên thiết bị"
                    },
                    icon = Icons.Rounded.PrivacyTip,
                    iconBackgroundColor = colorScheme.secondaryContainer,
                    iconTintColor = colorScheme.onSecondaryContainer,
                    position = ConnectedCardPosition.Middle,
                    onClick = { showPrivacyPolicyDialog = true }
                )

                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "オープンソースライセンス"
                        AppLanguage.SIMPLIFIED_CHINESE -> "开源许可证"
                        AppLanguage.TRADITIONAL_CHINESE -> "開源許可證"
                        AppLanguage.KOREAN -> "오픈소스 라이선스"
                        AppLanguage.ENGLISH -> "Open Source License"
                        AppLanguage.SPANISH -> "Licencias de código abierto"
                        AppLanguage.FRENCH -> "Licences open source"
                        AppLanguage.PORTUGUESE -> "Licenças de código aberto"
                        AppLanguage.RUSSIAN -> "Лицензии открытого ПО"
                        AppLanguage.VIETNAMESE -> "Giấy phép mã nguồn mở"
                    },
                    subtitle = "Apache License 2.0 & Third-Party Notices",
                    icon = Icons.Rounded.Policy,
                    iconBackgroundColor = colorScheme.surfaceVariant,
                    iconTintColor = colorScheme.onSurfaceVariant,
                    position = ConnectedCardPosition.Middle,
                    onClick = { showLicenseDialog = true }
                )

                Android15SettingsCard(
                    title = "Check for updates",
                    subtitle = "Current version: $versionName",
                    icon = Icons.Rounded.Update,
                    iconBackgroundColor = colorScheme.primaryContainer,
                    iconTintColor = colorScheme.onPrimaryContainer,
                    position = ConnectedCardPosition.Bottom,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = { updateCheckSignal++ }
                )
            }

            if (BuildConfig.ENABLE_EXTERNAL_DONATION_LINKS) {
                Spacer(modifier = Modifier.height(16.dp))

                // 開発者支援 (Buy Me a Coffee) カードグループ（GitHub 配信版のみ表示）
                Android15CardGroup {
                    Android15SettingsCard(
                        title = when (language) {
                            AppLanguage.JAPANESE -> "開発者を支援 (Buy Me a Coffee)"
                            AppLanguage.SIMPLIFIED_CHINESE -> "支持开发者 (Buy Me a Coffee)"
                            AppLanguage.TRADITIONAL_CHINESE -> "支持開發者 (Buy Me a Coffee)"
                            AppLanguage.KOREAN -> "개발자 후원하기 (Buy Me a Coffee)"
                            AppLanguage.ENGLISH -> "Support Developer (Buy Me a Coffee)"
                            AppLanguage.SPANISH -> "Apoyar al desarrollador (Buy Me a Coffee)"
                            AppLanguage.FRENCH -> "Soutenir le développeur (Buy Me a Coffee)"
                            AppLanguage.PORTUGUESE -> "Apoiar o desenvolvedor (Buy Me a Coffee)"
                            AppLanguage.RUSSIAN -> "Поддержать разработчика (Buy Me a Coffee)"
                            AppLanguage.VIETNAMESE -> "Ủng hộ nhà phát triển (Buy Me a Coffee)"
                        },
                        subtitle = when (language) {
                            AppLanguage.JAPANESE -> "buymeacoffee.com を開く"
                            AppLanguage.SIMPLIFIED_CHINESE -> "前往 buymeacoffee.com 请作者喝杯咖啡"
                            AppLanguage.TRADITIONAL_CHINESE -> "前往 buymeacoffee.com 請作者喝杯咖啡"
                            AppLanguage.KOREAN -> "buymeacoffee.com 열기"
                            AppLanguage.ENGLISH -> "Open buymeacoffee.com"
                            AppLanguage.SPANISH -> "Abrir buymeacoffee.com"
                            AppLanguage.FRENCH -> "Ouvrir buymeacoffee.com"
                            AppLanguage.PORTUGUESE -> "Abrir buymeacoffee.com"
                            AppLanguage.RUSSIAN -> "Открыть buymeacoffee.com"
                            AppLanguage.VIETNAMESE -> "Mở buymeacoffee.com"
                        },
                        icon = Icons.Rounded.LocalCafe,
                        iconBackgroundColor = colorScheme.secondaryContainer,
                        iconTintColor = colorScheme.onSecondaryContainer,
                        position = ConnectedCardPosition.Single,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            try {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://buymeacoffee.com")
                                )
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                statusToast?.cancel()
                                statusToast = Toast.makeText(
                                    context,
                                    when (language) {
                                        AppLanguage.JAPANESE -> "ブラウザを開けませんでした"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "无法打开浏览器"
                                        AppLanguage.TRADITIONAL_CHINESE -> "無法開啟瀏覽器"
                                        AppLanguage.KOREAN -> "브라우저를 열 수 없습니다"
                                        AppLanguage.ENGLISH -> "Could not open browser"
                                        AppLanguage.SPANISH -> "No se pudo abrir el navegador"
                                        AppLanguage.FRENCH -> "Impossible d'ouvrir le navigateur"
                                        AppLanguage.PORTUGUESE -> "Não foi possível abrir o navegador"
                                        AppLanguage.RUSSIAN -> "Не удалось открыть браузер"
                                        AppLanguage.VIETNAMESE -> "Không thể mở trình duyệt"
                                    },
                                    Toast.LENGTH_SHORT
                                ).apply { show() }
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 気象庁および公的機関の非公式アプリ免責表示カード（常時表示）
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.JAPANESE -> "※本アプリは気象庁公式のアプリではありません。気象庁やNOAA等の公的機関が提供するオープンデータを活用して開発された非公式サードパーティ製アプリです。災害・緊急時は気象庁や自治体の公式発表をご確認ください。"
                            AppLanguage.SIMPLIFIED_CHINESE -> "※本应用非日本气象厅等官方机构的官方应用。系利用气象厅及NOAA等公共开放数据开发的第三方应用。灾害及紧急情况下请以官方权威发布为准。"
                            AppLanguage.TRADITIONAL_CHINESE -> "※本應用程式非日本氣象廳等官方機構的官方應用程式。係利用氣象廳及NOAA等公共開放資料開發的第三方應用程式。災害及緊急情況下請以官方權威發布為準。"
                            AppLanguage.KOREAN -> "※ 이 앱은 일본 기상청(JMA)이나 NOAA 등 공공 기관의 공식 앱이 아니며, 오픈 데이터를 활용해 개발된 비공식 서드파티 앱입니다. 재난 및 비상 상황에서는 기상청 및 지자체의 공식 발표를 확인해 주세요."
                            AppLanguage.ENGLISH -> "Note: This is an unofficial third-party application and is not affiliated with the Japan Meteorological Agency (JMA), NOAA, or any government entity. In emergencies, please consult official announcements."
                            AppLanguage.SPANISH -> "Nota: Esta es una aplicación no oficial de terceros y no está afiliada a la Agencia Meteorológica de Japón (JMA), NOAA ni a ninguna entidad gubernamental. En emergencias, consulte los avisos oficiales."
                            AppLanguage.FRENCH -> "Remarque : Ceci est une application tierce non officielle, sans affiliation avec l'Agence météorologique du Japon (JMA), la NOAA ou tout organisme public. En cas d'urgence, consultez les annonces officielles."
                            AppLanguage.PORTUGUESE -> "Nota: Este é um aplicativo não oficial de terceiros e não tem vínculo com a Agência Meteorológica do Japão (JMA), NOAA ou qualquer órgão governamental. Em emergências, consulte os comunicados oficiais."
                            AppLanguage.RUSSIAN -> "Примечание: это неофициальное стороннее приложение, не связанное с JMA, NOAA или какими-либо государственными органами. В чрезвычайных ситуациях обращайтесь к официальным сообщениям."
                            AppLanguage.VIETNAMESE -> "Lưu ý: Đây là ứng dụng bên thứ ba không chính thức và không liên kết với Cơ quan Khí tượng Nhật Bản (JMA), NOAA hay bất kỳ cơ quan chính phủ nào. Trong trường hợp khẩn cấp, vui lòng theo dõi thông báo chính thức."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            // デバッグ設定が有効な場合、無効化（非表示に戻す）カードを表示
            if (isDebugUnlocked) {
                Spacer(modifier = Modifier.height(16.dp))
                Android15CardGroup {
                    Android15SettingsCard(
                        title = when (language) {
                            AppLanguage.JAPANESE -> "デバッグ設定を無効化する"
                            AppLanguage.SIMPLIFIED_CHINESE -> "禁用调试设置"
                            AppLanguage.TRADITIONAL_CHINESE -> "停用偵錯設定"
                            AppLanguage.KOREAN -> "디버그 설정 비활성화"
                            AppLanguage.ENGLISH -> "Disable Debug Settings"
                            AppLanguage.SPANISH -> "Desactivar ajustes de depuración"
                            AppLanguage.FRENCH -> "Désactiver les paramètres de débogage"
                            AppLanguage.PORTUGUESE -> "Desativar configurações de depuração"
                            AppLanguage.RUSSIAN -> "Отключить настройки отладки"
                            AppLanguage.VIETNAMESE -> "Tắt cài đặt gỡ lỗi"
                        },
                        subtitle = when (language) {
                            AppLanguage.JAPANESE -> "タップするとデバッグ設定が非表示に戻ります"
                            AppLanguage.SIMPLIFIED_CHINESE -> "点击后调试设置将重新隐藏"
                            AppLanguage.TRADITIONAL_CHINESE -> "點擊後偵錯設定將重新隱藏"
                            AppLanguage.KOREAN -> "탭하면 디버그 설정이 다시 숨겨집니다"
                            AppLanguage.ENGLISH -> "Hides debug settings until enabled again"
                            AppLanguage.SPANISH -> "Oculta los ajustes de depuración hasta volver a activarlos"
                            AppLanguage.FRENCH -> "Masque les paramètres de débogage jusqu'à réactivation"
                            AppLanguage.PORTUGUESE -> "Oculta as configurações de depuração até serem ativadas novamente"
                            AppLanguage.RUSSIAN -> "Скрывает настройки отладки до повторного включения"
                            AppLanguage.VIETNAMESE -> "Ẩn cài đặt gỡ lỗi cho đến khi được bật lại"
                        },
                        icon = Icons.Rounded.BugReport,
                        iconBackgroundColor = colorScheme.errorContainer.copy(alpha = 0.5f),
                        iconTintColor = colorScheme.onErrorContainer,
                        position = ConnectedCardPosition.Single,
                        onClick = {
                            onLockDebug()
                            statusToast?.cancel()
                            statusToast = Toast.makeText(
                                context,
                                when (language) {
                                    AppLanguage.JAPANESE -> "デバッグ設定を無効化しました"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "已禁用调试设置"
                                    AppLanguage.TRADITIONAL_CHINESE -> "已停用偵錯設定"
                                    AppLanguage.KOREAN -> "디버그 설정을 비활성화했습니다"
                                    AppLanguage.ENGLISH -> "Debug settings disabled"
                                    AppLanguage.SPANISH -> "Ajustes de depuración desactivados"
                                    AppLanguage.FRENCH -> "Paramètres de débogage désactivés"
                                    AppLanguage.PORTUGUESE -> "Configurações de depuração desativadas"
                                    AppLanguage.RUSSIAN -> "Настройки отладки отключены"
                                    AppLanguage.VIETNAMESE -> "Đã tắt cài đặt gỡ lỗi"
                                },
                                Toast.LENGTH_SHORT
                            ).apply { show() }
                        }
                    )
                }
            }
        }
    }

    if (showDataSourcesDialog) {
        DataSourcesCreditsDialog(
            language = language,
            onDismiss = { showDataSourcesDialog = false }
        )
    }

    if (showLicenseDialog) {
        OpenSourceLicenseDialog(
            language = language,
            onDismiss = { showLicenseDialog = false }
        )
    }

    if (showPrivacyPolicyDialog) {
        PrivacyPolicyDialog(
            language = language,
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    AppUpdateFlow(autoCheck = false, manualCheckSignal = updateCheckSignal)
}
