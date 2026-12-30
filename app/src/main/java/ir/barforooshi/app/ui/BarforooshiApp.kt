package ir.barforooshi.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.barforooshi.app.data.*
import ir.barforooshi.app.domain.FinancialRules
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Module(val title: String, val subtitle: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private data class MenuEntry(val title: String, val subtitle: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val target: String? = null)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarforooshiApp(database: AppDatabase) {
    var selected by remember { mutableStateOf("داشبورد") }
    val navigation = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    val people by database.personDao().observeAll().collectAsState(initial = emptyList())
    val cargos by database.cargoDao().observeAll().collectAsState(initial = emptyList())

    fun open(destination: String) {
        if (destination != selected) {
            navigation.add(selected)
            selected = destination
        }
    }
    fun goBack() {
        selected = if (navigation.isNotEmpty()) navigation.removeAt(navigation.lastIndex) else "داشبورد"
    }
    val context = LocalContext.current
    BackHandler(enabled = true) {
        if (selected != "داشبورد") goBack()
        else Toast.makeText(context, "در صفحه اصلی هستید", Toast.LENGTH_SHORT).show()
    }

    // ساختار منو مطابق فلوچارت نهایی کاربر؛ هر شاخه زیرمنوهای مستقل و متناسب دارد.
    val sections = listOf(
        MenuEntry("خریدار", "تعریف، دفتر حساب و مانده", Icons.Default.Person),
        MenuEntry("صاحبان بار", "اشخاص، ماشین‌ها، رانندگان و حساب‌ها", Icons.Default.LocalShipping),
        MenuEntry("حساب متفرقه", "دریافت، پرداخت و هزینه‌ها", Icons.Default.Receipt),
        MenuEntry("بار", "خرید، حق‌العمل‌کاری و پرونده‌ها", Icons.Default.Inventory),
        MenuEntry("دفتر باسکول", "ثبت وزن و محاسبه قیمت کل", Icons.Default.Scale),
        MenuEntry("صافی", "محاسبه و تسویه صاحبان بار", Icons.Default.Calculate),
        MenuEntry("بانک، فاکتور، شهرستان", "فاکتورها، حساب بانکی و مبادی بار", Icons.Default.AccountBalance)
    )
    val menus = mapOf(
        "خریدار" to listOf(
            MenuEntry("تعریف خریدار جدید", "ثبت مشخصات و کد یکتای خریدار", Icons.Default.PersonAdd, "اشخاص و صاحبان بار"),
            MenuEntry("فهرست خریداران", "مشاهده و مدیریت خریداران", Icons.Default.People, "اشخاص و صاحبان بار"),
            MenuEntry("دفتر حساب خریدار", "گردش بدهکار و بستانکار", Icons.Default.MenuBook, "گزارش‌ها"),
            MenuEntry("دریافت از خریدار", "ثبت وجه نقد یا بانکی", Icons.Default.Payments, "مالی و حسابداری"),
            MenuEntry("مانده بدهی خریداران", "گزارش مانده حساب اشخاص", Icons.Default.AccountBalanceWallet, "گزارش‌ها")
        ),
        "صاحبان بار" to listOf(
            MenuEntry("تعریف صاحب بار", "ثبت مشخصات و کد یکتا", Icons.Default.PersonAdd, "اشخاص و صاحبان بار"),
            MenuEntry("فهرست صاحبان بار", "مشاهده پرونده و حساب اشخاص", Icons.Default.People, "اشخاص و صاحبان بار"),
            MenuEntry("ماشین‌ها و رانندگان", "اطلاعات راننده و طرف‌های حمل", Icons.Default.LocalShipping, "نقش‌های اشخاص"),
            MenuEntry("دفتر حساب صاحب بار", "گردش بدهی و بستانکاری", Icons.Default.MenuBook, "گزارش‌ها"),
            MenuEntry("پیش‌پرداخت صاحبان بار", "پرداخت علی‌الحساب", Icons.Default.PriceCheck, "مالی و حسابداری"),
            MenuEntry("صافی‌های صاحب بار", "صافی‌های ثبت‌شده و مانده پرداخت", Icons.Default.ReceiptLong, "صافی و تسویه")
        ),
        "حساب متفرقه" to listOf(
            MenuEntry("ثبت پرداخت متفرقه", "پرداخت از صندوق یا بانک", Icons.Default.Outbox, "مالی و حسابداری"),
            MenuEntry("ثبت دریافت متفرقه", "دریافت وجه و ثبت سند", Icons.Default.MoveToInbox, "مالی و حسابداری"),
            MenuEntry("ثبت هزینه", "هزینه‌های جاری و عملیاتی", Icons.Default.Payments, "ثبت هزینه"),
            MenuEntry("گروه‌بندی هزینه‌ها", "تعریف سرفصل هزینه", Icons.Default.Category, "تعریف گروه هزینه"),
            MenuEntry("دفتر حساب متفرقه", "گردش حساب‌ها و اشخاص", Icons.Default.MenuBook, "گزارش‌ها")
        ),
        "بار" to listOf(
            MenuEntry("ثبت بار جدید", "فرم بارخرید یا حق‌العمل‌کاری", Icons.Default.NoteAdd, "پرونده‌های بار"),
            MenuEntry("فهرست بارها", "مشاهده و جست‌وجوی پرونده‌ها", Icons.Default.Inventory2, "پرونده‌های بار"),
            MenuEntry("بارهای خریداری‌شده", "پرونده‌های خرید قطعی", Icons.Default.ShoppingCart, "خرید"),
            MenuEntry("بارهای حق‌العمل‌کاری", "پرونده‌های امانی و درصدی", Icons.Default.Assignment, "پرونده‌های بار"),
            MenuEntry("ثبت خرید و بهای تمام‌شده", "وزن خرید، فی و هزینه تخلیه", Icons.Default.AttachMoney, "خرید"),
            MenuEntry("ثبت فروش و فاکتور", "فروش کالا به خریدار", Icons.Default.PointOfSale, "فروش"),
            MenuEntry("برگشت از فروش", "ثبت کالای برگشتی", Icons.Default.Undo, "برگشت از فروش"),
            MenuEntry("افت و ضایعات", "ثبت افت از موجودی بار", Icons.Default.RemoveCircle, "ثبت افت")
        ),
        "دفتر باسکول" to listOf(
            MenuEntry("ثبت قبض باسکول", "ثبت وزن ورودی و خروجی", Icons.Default.Scale, "ورود و باسکول"),
            MenuEntry("دفتر توزین‌ها", "مشاهده سوابق باسکول", Icons.Default.ListAlt, "ورود و باسکول"),
            MenuEntry("باسکول شهرستان", "ثبت اطلاعات توزین و مبدا", Icons.Default.LocationOn, "ورود و باسکول"),
            MenuEntry("گزارش وزن و خالص بار", "وزن ناخالص، طرف و خالص", Icons.Default.Assessment, "گزارش‌ها")
        ),
        "صافی" to listOf(
            MenuEntry("ایجاد صافی بار", "پس از اتمام فروش بار", Icons.Default.Calculate, "صافی و تسویه"),
            MenuEntry("فهرست صافی‌ها", "صافی‌های ثبت‌شده", Icons.Default.ReceiptLong, "صافی و تسویه"),
            MenuEntry("محاسبه حق‌العمل", "درصد یا مبلغ ثابت", Icons.Default.Percent, "صافی و تسویه"),
            MenuEntry("کرایه و کسورات", "هزینه‌های قابل کسر از صافی", Icons.Default.Receipt, "صافی و تسویه"),
            MenuEntry("پیش‌پرداخت و پرداخت نهایی", "کنترل مانده قابل پرداخت", Icons.Default.PriceCheck, "مالی و حسابداری"),
            MenuEntry("گزارش صافی‌های تسویه‌نشده", "پیگیری مانده صاحبان بار", Icons.Default.HourglassEmpty, "گزارش‌ها")
        ),
        "بانک، فاکتور، شهرستان" to listOf(
            MenuEntry("حساب‌های بانکی", "تعریف و مدیریت حساب‌ها", Icons.Default.AccountBalance, "مدیریت حساب‌های بانکی"),
            MenuEntry("صندوق و گردش وجه", "دریافت، پرداخت و انتقال", Icons.Default.AccountBalanceWallet, "مالی و حسابداری"),
            MenuEntry("فاکتور فروش", "صدور و مشاهده فاکتور", Icons.Default.Receipt, "فروش"),
            MenuEntry("فاکتورهای برگشتی", "سوابق برگشت از فروش", Icons.Default.Undo, "برگشت از فروش"),
            MenuEntry("چک‌های دریافتی و صادره", "ثبت، وصول و پرداخت چک", Icons.Default.ReceiptLong, "خزانه و چک‌ها"),
            MenuEntry("شهرستان‌ها و مبادی بار", "تعریف فهرست شهرستان و مبدا", Icons.Default.LocationCity, "تعریف شهرستان"),
            MenuEntry("گزارش گردش بانک", "مانده و گردش حساب بانکی", Icons.Default.Assessment, "گزارش‌ها")
        )
    )

    val isSection = selected.startsWith("منو:")
    val sectionTitle = selected.removePrefix("منو:")
    Scaffold(
        floatingActionButton = {
            val quickCreateDestination = when {
                selected == "منو:بار" -> "پرونده‌های بار"
                selected == "منو:دفتر باسکول" -> "ورود و باسکول"
                selected == "منو:صافی" -> "صافی و تسویه"
                selected == "منو:خریدار" || selected == "منو:صاحبان بار" -> "اشخاص و صاحبان بار"
                selected == "منو:حساب متفرقه" || selected == "منو:بانک، فاکتور، شهرستان" -> "مالی و حسابداری"
                selected == "پرونده‌های بار" || selected == "فروش" || selected == "اشخاص و صاحبان بار" || selected == "مالی و حسابداری" -> selected
                else -> null
            }
            if (quickCreateDestination != null) {
                FloatingActionButton(
                    onClick = {
                        if (quickCreateDestination == selected) {
                            Toast.makeText(context, "برای ثبت، فرم همین صفحه را تکمیل و دکمه ثبت را بزنید.", Toast.LENGTH_SHORT).show()
                        } else open(quickCreateDestination)
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Default.Add, contentDescription = "ثبت جدید") }
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (selected == "داشبورد") "Mive" else if (isSection) sectionTitle else selected, fontWeight = FontWeight.Bold)
                        if (selected == "داشبورد") Text("مدیریت هوشمند بار و فروش", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    Box {
                        IconButton(onClick = { rightMenuExpanded = true }) {
                            Icon(Icons.Default.Menu, contentDescription = "فهرست بخش‌ها")
                        }
                        DropdownMenu(expanded = rightMenuExpanded, onDismissRequest = { rightMenuExpanded = false }) {
                            sections.forEach { section ->
                                DropdownMenuItem(
                                    text = { Text(section.title, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = { Icon(section.icon, null) },
                                    onClick = { rightMenuExpanded = false; open("منو:${section.title}") }
                                )
                            }
                            HorizontalDivider()
                            listOf(
                                "تاریخ کلی اپلیکیشن" to "تغییر تاریخ روز",
                                "چک صادره و دریافتی" to "خزانه و چک‌ها",
                                "پیام کوتاه SMS" to "پیامک",
                                "تراز روزانه، ماهانه و سالانه" to "گزارش‌ها",
                                "شرکا و سهم‌الشرکه" to "آورده و برداشت شرکا",
                                "حساب‌های بانکی" to "مدیریت حساب‌های بانکی",
                                "سیستم کدگذاری یکتا" to "سیستم کدگذاری یکتا",
                                "پشتیبان‌گیری: ذخیره و بارگذاری" to "تنظیمات و پشتیبان‌گیری"
                            ).forEach { (label, destination) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        rightMenuExpanded = false
                                        if (destination == "پیامک") {
                                            runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))) }
                                                .onFailure { Toast.makeText(context, "برنامه پیامک در دستگاه پیدا نشد.", Toast.LENGTH_SHORT).show() }
                                        } else open(destination)
                                    }
                                )
                            }
                            if (selected != "داشبورد") {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("بازگشت به منوی قبل") },
                                    leadingIcon = { Icon(Icons.Default.ArrowForward, null) },
                                    onClick = { rightMenuExpanded = false; goBack() }
                                )
                            }
                        }
                    }
                },
                actions = { }
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = selected,
            label = "barforooshi-page-transition",
            transitionSpec = {
                (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 18 }) togetherWith
                    (fadeOut(tween(120)) + slideOutHorizontally(tween(120)) { -it / 24 })
            }
        ) { page ->
          when {
            page == "اشخاص و صاحبان بار" -> PeopleScreen(database, people, Modifier.padding(padding))
            page == "پرونده‌های بار" -> CargoScreen(database, people, cargos, Modifier.padding(padding))
            page == "ورود و باسکول" -> IntakeScreen(database, cargos, Modifier.padding(padding))
            page == "ثبت افت" -> LossScreen(database, cargos, Modifier.padding(padding))
            page == "خرید" -> PurchaseScreen(database, cargos, Modifier.padding(padding))
            page == "فروش" -> SalesScreen(database, people, cargos, Modifier.padding(padding))
            page == "برگشت از فروش" -> ReturnScreen(database, Modifier.padding(padding))
            page == "صافی و تسویه" -> SettlementScreen(database, cargos, Modifier.padding(padding))
            page == "مالی و حسابداری" -> MoneyScreen(database, people, cargos, Modifier.padding(padding))
            page == "خزانه و چک‌ها" -> TreasuryScreen(database, people, Modifier.padding(padding))
            page == "گزارش‌ها" -> FinancialReportsScreen(database, people, cargos, Modifier.padding(padding))
            page == "ثبت هزینه" -> ExtendedFinanceScreen(database, people, "EXPENSE", Modifier.padding(padding))
            page == "آورده و برداشت شرکا" -> ExtendedFinanceScreen(database, people, "PARTNER", Modifier.padding(padding))
            page == "مدیریت حساب‌های بانکی" -> ExtendedFinanceScreen(database, people, "BANK", Modifier.padding(padding))
            page == "نقش‌های اشخاص" -> ExtendedFinanceScreen(database, people, "ROLE", Modifier.padding(padding))
            page == "تعریف شهرستان" -> OperationalCatalogScreen(database, "CITY", "تعریف شهرستان‌ها و مبادی بار", Modifier.padding(padding))
            page == "سیستم کدگذاری یکتا" -> CodeSystemScreen(Modifier.padding(padding))
            page == "تنظیمات و پشتیبان‌گیری" -> BackupSettingsScreen(database, Modifier.padding(padding))
            page == "تاریخچه عملیات" -> AuditHistoryScreen(database, Modifier.padding(padding))
            page == "تعریف کالا و بسته‌بندی" -> OperationalCatalogScreen(database, "ITEM", "تعریف کالا و بسته‌بندی", Modifier.padding(padding))
            page == "تعریف روش پرداخت" -> OperationalCatalogScreen(database, "PAYMENT", "تعریف روش پرداخت", Modifier.padding(padding))
            page == "تعریف گروه هزینه" -> OperationalCatalogScreen(database, "EXPENSE_GROUP", "تعریف گروه هزینه", Modifier.padding(padding))
            page == "تنظیمات چاپ" -> OperationalCatalogScreen(database, "PRINT", "تنظیمات چاپ", Modifier.padding(padding))
            page == "تغییر تاریخ روز" -> OperationalCatalogScreen(database, "BUSINESS_DATE", "تاریخ عملیاتی", Modifier.padding(padding))
            page == "داشبورد" -> {
                LazyColumn(
                    Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Card(shape = MaterialTheme.shapes.extraLarge, elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                            Image(
                                painter = painterResource(id = ir.barforooshi.app.R.drawable.mive_fruit_header),
                                contentDescription = "تصویر میوه‌های تازه Mive",
                                modifier = Modifier.fillMaxWidth().height(126.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Mive", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                                Text("مدیریت هوشمند بار و فروش", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFF101010)),
                            shape = MaterialTheme.shapes.extraLarge,
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(color = androidx.compose.ui.graphics.Color(0xFFA01020), shape = MaterialTheme.shapes.medium) {
                                        Icon(Icons.Default.Store, null, Modifier.padding(10.dp), tint = androidx.compose.ui.graphics.Color.White)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("Mive", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                                        Text("سامانه یکپارچه مدیریت و حسابداری", color = androidx.compose.ui.graphics.Color(0xFFBDBDBD), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text("عملکرد مجموعه", color = androidx.compose.ui.graphics.Color(0xFFBDBDBD), style = MaterialTheme.typography.labelMedium)
                                Text("آماده مدیریت امروز", color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(color = androidx.compose.ui.graphics.Color(0xFF292929), shape = MaterialTheme.shapes.large) {
                                        Text("${cargos.size} پرونده بار", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium)
                                    }
                                    Surface(color = androidx.compose.ui.graphics.Color(0xFF292929), shape = MaterialTheme.shapes.large) {
                                        Text("${people.size} شخص", color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiveMetricTile("پرونده‌های بار", cargos.size.toString(), Icons.Default.Inventory2, androidx.compose.ui.graphics.Color(0xFFA01020), Modifier.weight(1f)) { open("منو:بار") }
                            LiveMetricTile("اشخاص", people.size.toString(), Icons.Default.People, androidx.compose.ui.graphics.Color(0xFF101010), Modifier.weight(1f)) { open("منو:خریدار") }
                        }
                    }
                    item { Text("دسترسی سریع", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold) }
                    items(sections.chunked(2).size) { index ->
                        val pair = sections.chunked(2)[index]
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEachIndexed { tileIndex, item ->
                                val palette = listOf(
                                    androidx.compose.ui.graphics.Color(0xFFA01020),
                                    androidx.compose.ui.graphics.Color(0xFF101010),
                                    androidx.compose.ui.graphics.Color(0xFFE88791),
                                    androidx.compose.ui.graphics.Color(0xFFF2A72F)
                                )
                                LiveModuleTile(item.title, item.subtitle, item.icon, palette[(index * 2 + tileIndex) % palette.size], Modifier.weight(1f)) { open("منو:${item.title}") }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    item {
                        Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Insights, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("گزارش‌های مدیریتی", fontWeight = FontWeight.Bold)
                                    Text("تراز، سود و زیان، موجودی و گردش حساب", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { open("گزارش‌ها") }) { Icon(Icons.Default.ChevronLeft, null) }
                            }
                        }
                    }
                }
            }
            isSection -> {
                val entries = menus[sectionTitle].orEmpty()
                LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(entries) { entry ->
                        Card(onClick = { open(entry.target ?: resolveMenuDestination(entry.title, sectionTitle)) }, shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                            Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primary) {
                                    Icon(entry.icon, null, Modifier.padding(12.dp), tint = androidx.compose.ui.graphics.Color.White)
                                }
                                Spacer(Modifier.width(13.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(entry.title, fontWeight = FontWeight.Bold)
                                    if (entry.subtitle.isNotBlank()) Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.Default.ChevronLeft, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            else -> {
                Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Construction, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(page, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("این بخش در نقشه راه برنامه تعریف شده است، اما فرم اجرایی و اتصال اطلاعات آن هنوز پیاده‌سازی نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = { goBack() }) { Text("بازگشت به منوی قبل") }
                }
            }
        }
        }
    }
}



@Composable
private fun CodeSystemScreen(modifier: Modifier = Modifier) {
    val rows = listOf(
        "اشخاص" to "شناسه داخلی خودکار برای خریدار، صاحب بار، راننده و شریک",
        "کالا و بسته‌بندی" to "تعریف و نگهداری در فهرست اطلاعات پایه؛ اتصال کد نمایشی مستقل به فرم‌ها در مرحله تکمیل کدگذاری انجام می‌شود",
        "پرونده‌های بار" to "شناسه خودکار پرونده برای پیگیری خرید، حق‌العمل و فروش",
        "توزین‌ها و فاکتورها" to "شناسه مستقل برای سوابق باسکول و اسناد فروش",
        "صافی‌ها" to "شناسه یکتا برای هر برگه صافی و تسویه"
    )
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("سیستم کدگذاری یکتا", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("شناسه‌ها به‌صورت خودکار و افزایشی از شماره ۱ در هر گروه ساخته می‌شوند و پس از ثبت، برای همان رکورد ثابت می‌مانند.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(rows) { (title, description) ->
            Card(shape = MaterialTheme.shapes.large) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tag, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, fontWeight = FontWeight.Bold)
                        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Text("برای تعریف یا اصلاح کالا و بسته‌بندی از بخش «تعریف کالا و بسته‌بندی» استفاده کنید. کد رکوردها توسط پایگاه داده تخصیص داده می‌شود.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun OperationalCatalogScreen(
    db: AppDatabase,
    category: String,
    title: String,
    modifier: Modifier = Modifier
) {
    val dao = db.extendedFinanceDao()
    val prefix = "$category:%"
    val entries by dao.observeOperationalSettings(prefix).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var value by remember { mutableStateOf("") }
    var editingKey by remember { mutableStateOf<String?>(null) }
    var searchText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val help = when (category) {
        "ITEM" -> "نام کالا یا نوع بسته‌بندی را وارد کنید."
        "PAYMENT" -> "روش‌های مجاز دریافت و پرداخت را تعریف کنید."
        "EXPENSE_GROUP" -> "گروه‌هایی مانند حمل، تخلیه، کارگری و سایر هزینه‌ها را ثبت کنید."
        "PRINT" -> "عنوان یا مقدار تنظیم چاپ را ثبت کنید؛ این اطلاعات فعلاً تنظیمات متنی هستند."
        "CITY" -> "نام شهرستان یا مبدا بار را وارد کنید."
        else -> "تاریخ عملیاتی را با قالب سال/ماه/روز وارد کنید."
    }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it; error = "" },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text(if (category == "BUSINESS_DATE") "تاریخ سال/ماه/روز" else if (category == "CITY") "نام شهرستان یا مبدا" else "عنوان") }
            )
            Button(
                enabled = value.isNotBlank() && !busy,
                onClick = {
                    val clean = value.trim()
                    val dateParts = clean.split("/")
                    val validDate = dateParts.size == 3 &&
                        dateParts[0].length == 4 &&
                        dateParts[0].toIntOrNull() != null &&
                        (dateParts[1].toIntOrNull() ?: 0) in 1..12 &&
                        (dateParts[2].toIntOrNull() ?: 0) in 1..31
                    val duplicate = entries.any {
                        it.settingKey != editingKey && it.settingValue.trim().equals(clean, ignoreCase = true)
                    }
                    if (category == "BUSINESS_DATE" && !validDate) {
                        error = "تاریخ را به شکل سال/ماه/روز معتبر وارد کنید."
                    } else if (category != "BUSINESS_DATE" && duplicate) {
                        error = "این عنوان قبلاً ثبت شده است."
                    } else {
                        busy = true
                        scope.launch {
                            try {
                                val key = editingKey
                                    ?: if (category == "BUSINESS_DATE") "$category:ACTIVE" else "$category:${System.currentTimeMillis()}"
                                dao.saveOperationalSetting(OperationalSettingEntity(settingKey = key, settingValue = clean))
                                value = ""
                                editingKey = null
                                error = ""
                            } catch (e: Exception) {
                                error = e.message ?: "ذخیره اطلاعات انجام نشد."
                            } finally { busy = false }
                        }
                    }
                }
            ) { Text(if (editingKey == null) "ثبت" else "ذخیره تغییرات") }
            if (editingKey != null) {
                TextButton(onClick = { editingKey = null; value = ""; error = "" }) {
                    Text("انصراف از ویرایش")
                }
            }
        }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        if (entries.isEmpty()) {
            Card(Modifier.fillMaxWidth()) { Text("هنوز موردی ثبت نشده است.", Modifier.padding(14.dp)) }
        } else {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("جست‌وجو در موارد ثبت‌شده") }
            )
            val visibleEntries = entries.filter { it.settingValue.contains(searchText, ignoreCase = true) }
            Text("نمایش ${visibleEntries.size} مورد از ${entries.size} مورد", style = MaterialTheme.typography.labelLarge)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(visibleEntries, key = { it.settingKey }) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.settingValue, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                            IconButton(onClick = {
                                value = item.settingValue
                                editingKey = item.settingKey
                                error = ""
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    try {
                                        dao.deleteOperationalSetting(item.settingKey)
                                        if (editingKey == item.settingKey) { editingKey = null; value = "" }
                                    }
                                    catch (e: Exception) { error = e.message ?: "حذف انجام نشد." }
                                }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditHistoryScreen(db: AppDatabase, modifier: Modifier = Modifier) {
    val logs by db.operationsDao().observeAuditLogs().collectAsState(initial = emptyList())
    val persianDate = remember { java.text.SimpleDateFormat("yyyy/MM/dd  HH:mm", java.util.Locale("fa", "IR")) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("تاریخچه عملیات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("آخرین ۵۰۰ رویداد ثبت‌شده در برنامه", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (logs.isEmpty()) {
            Card(Modifier.fillMaxWidth()) { Text("هنوز رویدادی برای نمایش ثبت نشده است.", Modifier.padding(16.dp)) }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(logs, key = { it.id }) { log ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(auditEntityTitle(log.entityType), fontWeight = FontWeight.Bold)
                                Text(auditActionTitle(log.action), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(log.detail, style = MaterialTheme.typography.bodyMedium)
                            Text(persianDate.format(java.util.Date(log.createdAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun accountTypeTitle(type: String): String = when (type) {
    "ASSET" -> "دارایی"
    "LIABILITY" -> "بدهی"
    "EQUITY" -> "حقوق مالکانه"
    "REVENUE" -> "درآمد"
    "EXPENSE" -> "هزینه"
    else -> "نامشخص"
}

private fun auditEntityTitle(type: String): String = when (type) {
    "CARGO" -> "پرونده بار"
    "PURCHASE", "ITEM_PURCHASE" -> "خرید"
    "SALE" -> "فروش"
    "SALE_RETURN" -> "برگشت از فروش"
    "MONEY" -> "دریافت و پرداخت"
    "CHECK" -> "چک"
    "TREASURY" -> "خزانه"
    "EXPENSE" -> "هزینه"
    "SHAREHOLDER" -> "شرکا"
    "FREIGHT" -> "کرایه حمل"
    "OWNER_ADVANCE", "OWNER_SETTLEMENT" -> "تسویه صاحب بار"
    else -> "سایر عملیات"
}

private fun auditActionTitle(action: String): String = when (action) {
    "CREATE" -> "ایجاد"
    "INTAKE" -> "ورود بار"
    "LOSS" -> "ثبت افت"
    "CLOSE" -> "تسویه نهایی"
    "REGISTER" -> "ثبت"
    "CLEAR" -> "وصول / پرداخت"
    "BOUNCE" -> "برگشت چک"
    "TRANSFER" -> "انتقال"
    "OWNER_PAYMENT" -> "پرداخت به صاحب بار"
    "BUYER_RECEIPT" -> "دریافت از خریدار"
    else -> "سایر"
}


private fun resolveMenuDestination(title: String, section: String): String = when (section) {
    "عملیات بار" -> when {
        title.contains("باسکول") || title.contains("وزن ورودی") -> "ورود و باسکول"
        title.contains("خرید") -> "خرید"
        title.contains("موجودی") || title.contains("بارنامه") || title.contains("حق‌العمل") -> "پرونده‌های بار"
        title.contains("کرایه") -> "مالی و حسابداری"
        else -> "پرونده‌های بار"
    }
    "فروش" -> when {
        title.contains("برگشت") -> "برگشت از فروش"
        title.contains("دریافت") || title.contains("روش") -> "مالی و حسابداری"
        title.contains("خریدار") || title.contains("اعتبار") -> "اشخاص و صاحبان بار"
        else -> "فروش"
    }
    "صافی و تسویه" -> when {
        title.contains("افت") || title.contains("ضایعات") -> "ثبت افت"
        title.contains("صافی") || title.contains("حق‌العمل") || title.contains("کسورات") || title.contains("تسویه") || title.contains("هزینه") -> "صافی و تسویه"
        else -> "صافی و تسویه"
    }
    "اشخاص و حساب‌ها" -> if (title.contains("گردش") || title.contains("مانده") || title.contains("بدهکار") || title.contains("بستانکار")) "گزارش‌ها" else "اشخاص و صاحبان بار"
    "مالی و حسابداری" -> when {
        title.contains("چک") -> "خزانه و چک‌ها"
        title.contains("هزینه") -> "ثبت هزینه"
        title.contains("شریک") || title.contains("آورده") || title.contains("برداشت") -> "آورده و برداشت شرکا"
        title.contains("بانک") -> "مدیریت حساب‌های بانکی"
        title.contains("دفتر") || title.contains("گردش") || title.contains("تسویه حساب") -> "گزارش‌ها"
        else -> "مالی و حسابداری"
    }
    "گزارشات" -> "گزارش‌ها"
    "تنظیمات" -> when {
        title.contains("پشتیبان") || title.contains("بازیابی") -> "تنظیمات و پشتیبان‌گیری"
        title.contains("کالا") || title.contains("بسته‌بندی") -> "تعریف کالا و بسته‌بندی"
        title.contains("روش پرداخت") -> "تعریف روش پرداخت"
        title.contains("گروه هزینه") -> "تعریف گروه هزینه"
        title.contains("چاپ") -> "تنظیمات چاپ"
        title.contains("تاریخ") -> "تغییر تاریخ روز"
        else -> "تنظیمات و پشتیبان‌گیری"
    }
    else -> title
}

@Composable
private fun LiveMetricTile(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier.animateContentSize(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = accent, shape = MaterialTheme.shapes.medium) { Icon(icon, null, Modifier.padding(9.dp), tint = androidx.compose.ui.graphics.Color.White) }
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(Modifier.fillMaxWidth().height(4.dp), color = accent, shape = MaterialTheme.shapes.small) {}
        }
    }
}

@Composable
private fun LiveModuleTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier.heightIn(min = 142.dp).animateContentSize(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = accent, shape = MaterialTheme.shapes.medium) { Icon(icon, null, Modifier.padding(10.dp), tint = androidx.compose.ui.graphics.Color.White) }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { Icon(Icons.Default.ArrowBack, null, tint = accent) }
        }
    }
}

@Composable
private fun SummaryTile(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, shape = MaterialTheme.shapes.large) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackupSettingsScreen(db: AppDatabase, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("نسخه پشتیبان به‌صورت رمزگذاری‌شده با AES-GCM ذخیره می‌شود.") }
    val createBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = "در حال تهیه نسخه پشتیبان…"
            try {
                withContext(Dispatchers.IO) { EncryptedBackup.export(context, uri) }
                status = "نسخه پشتیبان رمزگذاری‌شده با موفقیت ذخیره شد."
                Toast.makeText(context, "پشتیبان ذخیره شد", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                status = "تهیه پشتیبان ناموفق بود: ${e.message ?: "خطای ناشناخته"}"
            } finally { busy = false }
        }
    }
    val selectBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            busy = true
            status = "در حال بررسی و بازیابی نسخه پشتیبان…"
            try {
                withContext(Dispatchers.IO) { EncryptedBackup.restore(context, uri) }
                status = "بازیابی با موفقیت انجام شد. برنامه را کاملاً ببندید و دوباره باز کنید."
                Toast.makeText(context, "بازیابی انجام شد؛ برنامه را دوباره باز کنید", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                status = "بازیابی ناموفق بود: ${e.message ?: "خطای ناشناخته"}"
            } finally { busy = false }
        }
    }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("پشتیبان‌گیری امن", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("فایل پشتیبان با کلید اختصاصی همین دستگاه رمزگذاری می‌شود. برای بازیابی، فعلاً باید از همان دستگاهی استفاده شود که پشتیبان را ساخته است.")
        Button(
            onClick = { createBackup.launch("barforooshi_backup_${System.currentTimeMillis()}.bfbk") },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "لطفاً صبر کنید…" else "تهیه نسخه پشتیبان رمزگذاری‌شده") }
        OutlinedButton(
            onClick = { selectBackup.launch(arrayOf("application/octet-stream", "application/*", "*/*")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("بازیابی از فایل پشتیبان") }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Card(Modifier.fillMaxWidth()) {
            Text(status, Modifier.padding(16.dp), color = if (status.contains("ناموفق")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        }
        HorizontalDivider()
        Text("نکته مهم", fontWeight = FontWeight.Bold)
        Text("کلید رمزگذاری در مخزن امن کلیدهای دستگاه باقی می‌ماند و داخل فایل پشتیبان قرار نمی‌گیرد. بنابراین حذف برنامه یا تعویض گوشی ممکن است بازیابی این فایل را ناممکن کند. پیش از پاک‌کردن برنامه، فایل و کلید دستگاه را حفظ کنید.")
        Text("هشدار: بازیابی، اطلاعات فعلی را با اطلاعات فایل پشتیبان جایگزین می‌کند. فقط فایل همین دستگاه و همین نسخه برنامه قابل بازیابی است. پیش از بازیابی، از اطلاعات فعلی نیز پشتیبان بگیرید.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PeopleScreen(db: AppDatabase, people: List<PersonEntity>, modifier: Modifier = Modifier) {
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("تعریف شخص", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(name, { name = it }, label = { Text("نام و نام خانوادگی / عنوان") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(mobile, { mobile = it }, label = { Text("شماره تماس (اختیاری)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        Button(onClick = {
            if (name.isBlank()) error = "نام شخص را وارد کنید."
            else scope.launch {
                db.personDao().insert(PersonEntity(name = name.trim(), mobile = mobile.trim()))
                name = ""; mobile = ""; error = ""
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("ثبت شخص") }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text("اشخاص ثبت‌شده: ${people.size}", fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(people) { p ->
                ListItem(headlineContent = { Text(p.name) }, supportingContent = { if (p.mobile.isNotBlank()) Text(p.mobile) })
                HorizontalDivider()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CargoScreen(db: AppDatabase, people: List<PersonEntity>, cargos: List<CargoFileEntity>, modifier: Modifier = Modifier) {
    var number by remember { mutableStateOf("") }
    val itemNames = remember { mutableStateListOf("") }
    var ownerId by remember { mutableStateOf<Long?>(null) }
    var arrangement by remember { mutableStateOf("PURCHASED") }
    var commissionMethod by remember { mutableStateOf("PERCENT") }
    var rate by remember { mutableStateOf("5") }
    var manual by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("ایجاد پرونده بار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(number, { number = it }, label = { Text("شماره پرونده یکتا") }, modifier = Modifier.fillMaxWidth().height(56.dp), singleLine = true)
        Text("ردیف‌های کالا در این پرونده", style = MaterialTheme.typography.labelLarge)
        itemNames.forEachIndexed { index, item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = item, onValueChange = { itemNames[index] = it },
                    label = { Text("نام کالا ${index + 1}") }, modifier = Modifier.weight(1f), singleLine = true
                )
                if (itemNames.size > 1) {
                    IconButton(onClick = { itemNames.removeAt(index) }) { Icon(Icons.Default.RemoveCircle, "حذف ردیف") }
                }
            }
        }
        TextButton(onClick = { if (itemNames.size < 20) itemNames.add("") }) { Text("افزودن ردیف کالا") }
        Text("صاحب بار", style = MaterialTheme.typography.labelLarge)
        var expanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = people.firstOrNull { it.id == ownerId }?.name ?: "انتخاب صاحب بار",
                onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth().height(56.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                people.forEach { p -> DropdownMenuItem(text = { Text(p.name) }, onClick = { ownerId = p.id; expanded = false }) }
            }
        }
        Text("نوع پرونده")
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = arrangement == "PURCHASED", onClick = { arrangement = "PURCHASED" }); Text("خریداری‌شده")
            Spacer(Modifier.width(12.dp))
            RadioButton(selected = arrangement == "COMMISSION", onClick = { arrangement = "COMMISSION" }); Text("حق‌العمل‌کاری")
        }
        if (arrangement == "COMMISSION") {
            Text("روش تعیین حق‌العمل")
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = commissionMethod == "PERCENT", onClick = { commissionMethod = "PERCENT" }); Text("درصدی")
                Spacer(Modifier.width(12.dp))
                RadioButton(selected = commissionMethod == "MANUAL", onClick = { commissionMethod = "MANUAL" }); Text("مبلغ ثابت")
            }
            if (commissionMethod == "PERCENT") {
                OutlinedTextField(rate, { rate = it }, label = { Text("درصد حق‌العمل (مثلاً ۵)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().height(56.dp))
            } else {
                OutlinedTextField(manual, { manual = it }, label = { Text("مبلغ ثابت حق‌العمل (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
            }
        }
        Button(onClick = {
            val owner = ownerId
            val pct = rate.toDoubleOrNull()
            val validItems = itemNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (number.isBlank() || validItems.isEmpty()) error = "شماره پرونده و حداقل یک نام کالا الزامی است."
            else if (owner == null) error = "صاحب بار را انتخاب کنید."
            else if (cargos.any { it.fileNumber == number.trim() }) error = "این شماره پرونده قبلاً ثبت شده است."
            else if (arrangement == "COMMISSION" && commissionMethod == "PERCENT" && (pct == null || pct < 0 || pct > 100)) error = "درصد حق‌العمل معتبر نیست."
            else if (arrangement == "COMMISSION" && commissionMethod == "MANUAL" && ((manual.toLongOrNull() ?: 0L) <= 0L)) error = "مبلغ ثابت حق‌العمل معتبر نیست."
            else scope.launch {
                db.cargoDao().insertCargoWithItems(CargoFileEntity(
                    fileNumber = number.trim(), ownerPersonId = owner, cargoTitle = validItems.joinToString("، "),
                    arrangement = arrangement,
                    commissionMethod = if (arrangement == "COMMISSION") commissionMethod else "PERCENT",
                    commissionRateBasisPoints = if (arrangement == "COMMISSION" && commissionMethod == "PERCENT") ((pct!! * 100).toInt()) else 0,
                    commissionManualRial = if (arrangement == "COMMISSION" && commissionMethod == "MANUAL") manual.toLong() else 0L
                ), validItems)
                number = ""; itemNames.clear(); itemNames.add(""); manual = ""; error = ""
            }
        }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("ثبت پرونده") }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text("پرونده‌ها: ${cargos.size}", fontWeight = FontWeight.Bold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cargos) { c ->
                val owner = people.firstOrNull { it.id == c.ownerPersonId }?.name ?: "صاحب بار نامشخص"
                ListItem(
                    headlineContent = { Text("${c.fileNumber} ـ ${c.cargoTitle}") },
                    supportingContent = { Text("$owner · ${if (c.arrangement == "PURCHASED") "خریداری‌شده" else "حق‌العمل‌کاری"}") }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun IntakeScreen(db: AppDatabase, cargos: List<CargoFileEntity>, modifier: Modifier = Modifier) {
    var cargoId by remember { mutableStateOf<Long?>(null) }
    var itemId by remember { mutableStateOf<Long?>(null) }
    val cargoItems by db.cargoDao().observeItems(cargoId ?: 0L).collectAsState(initial = emptyList())
    LaunchedEffect(cargoId, cargoItems) { if (cargoItems.size == 1) itemId = cargoItems.first().id else if (cargoItems.none { it.id == itemId }) itemId = null }
    var gross by remember { mutableStateOf("") }
    var tare by remember { mutableStateOf("") }
    var ticket by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf("DESTINATION") }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("ثبت باسکول و ورود بار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        CargoDropdown(cargos, cargoId) { cargoId = it; itemId = null }
        CargoItemDropdown(cargoItems, itemId) { itemId = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(stage == "ORIGIN", { stage = "ORIGIN" }); Text("مبدأ")
            RadioButton(stage == "DESTINATION", { stage = "DESTINATION" }); Text("مقصد")
        }
        OutlinedTextField(ticket, { ticket = it }, label = { Text("شماره قبض باسکول") }, modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(gross, { gross = it }, label = { Text("وزن ناخالص (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(tare, { tare = it }, label = { Text("وزن خالی (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().height(56.dp))
        val grossGramsPreview = FinancialRules.kilogramsToGrams(gross) ?: 0L
        val tareGramsPreview = FinancialRules.kilogramsToGrams(tare) ?: 0L
        val netGramsPreview = (grossGramsPreview - tareGramsPreview).coerceAtLeast(0L)
        Text("وزن خالص محاسبه‌شده: ${"%.3f".format(netGramsPreview / 1000.0)} کیلوگرم")
        Button(onClick = {
            val id = cargoId
            val g = FinancialRules.kilogramsToGrams(gross)
            val t = FinancialRules.kilogramsToGrams(tare)
            if (id == null) message = "پرونده را انتخاب کنید."
            else if (cargoItems.isNotEmpty() && itemId == null) message = "نوع کالا را انتخاب کنید."
            else if (g == null || t == null || g <= 0 || t < 0 || g < t) message = "وزن‌ها را حداکثر تا سه رقم اعشار و به‌صورت معتبر وارد کنید."
            else scope.launch {
                runCatching {
                    db.operationsDao().recordIntake(
                        cargoId = id,
                        netWeightGrams = g - t,
                        grossWeightGrams = g,
                        tareWeightGrams = t,
                        stage = stage, ticketNumber = ticket.trim(), itemId = itemId
                    )
                }.onSuccess { message = if (stage == "DESTINATION") "باسکول مقصد ثبت شد و موجودی انبار افزایش یافت." else "باسکول مبدأ ثبت شد؛ موجودی انبار تغییری نکرد."; gross = ""; tare = ""; ticket = "" }
                 .onFailure { message = it.message ?: "خطا در ثبت اطلاعات" }
            }
        }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text(if (stage == "DESTINATION") "ثبت باسکول مقصد و ورود به موجودی" else "ثبت باسکول مبدأ") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun LossScreen(db: AppDatabase, cargos: List<CargoFileEntity>, modifier: Modifier = Modifier) {
    var cargoId by remember { mutableStateOf<Long?>(null) }
    var itemId by remember { mutableStateOf<Long?>(null) }
    val cargoItems by db.cargoDao().observeItems(cargoId ?: 0L).collectAsState(initial = emptyList())
    LaunchedEffect(cargoId, cargoItems) { if (cargoItems.size == 1) itemId = cargoItems.first().id else if (cargoItems.none { it.id == itemId }) itemId = null }
    var loss by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("افت ثبت‌شده") }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("ثبت افت بار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        CargoDropdown(cargos, cargoId) { cargoId = it; itemId = null }
        CargoItemDropdown(cargoItems, itemId) { itemId = it }
        OutlinedTextField(loss, { loss = it }, label = { Text("مقدار افت (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(note, { note = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth().height(56.dp))
        Button(onClick = {
            val id = cargoId
            val grams = FinancialRules.kilogramsToGrams(loss)
            if (id == null) message = "پرونده را انتخاب کنید."
            else if (cargoItems.isNotEmpty() && itemId == null) message = "نوع کالا را انتخاب کنید."
            else if (grams == null || grams <= 0) message = "مقدار افت معتبر نیست؛ حداکثر سه رقم اعشار وارد کنید."
            else scope.launch {
                runCatching { db.operationsDao().recordLoss(id, grams, note, itemId) }
                    .onSuccess { message = "افت از موجودی قابل فروش کسر شد."; loss = "" }
                    .onFailure { message = it.message ?: "خطا در ثبت افت" }
            }
        }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("ثبت افت و کسر از موجودی") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CargoDropdown(cargos: List<CargoFileEntity>, selectedId: Long?, onSelected: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = cargos.firstOrNull { it.id == selectedId }?.let { "${it.fileNumber} ـ ${it.cargoTitle}" } ?: "انتخاب پرونده بار",
            onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            cargos.forEach { c ->
                DropdownMenuItem(text = { Text("${c.fileNumber} ـ ${c.cargoTitle}") }, onClick = { onSelected(c.id); expanded = false })
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CargoItemDropdown(items: List<CargoItemEntity>, selectedId: Long?, onSelected: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    if (items.isEmpty()) {
        Text("برای این پرونده ردیف کالایی ثبت نشده است.", color = MaterialTheme.colorScheme.error)
        return
    }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = items.firstOrNull { it.id == selectedId }?.let { "${it.itemName}${if (it.variety.isNotBlank()) " ـ ${it.variety}" else ""}" } ?: "انتخاب نوع کالا",
            onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text("${item.itemName}${if (item.variety.isNotBlank()) " ـ ${item.variety}" else ""}") },
                    onClick = { onSelected(item.id); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun PurchaseScreen(db: AppDatabase, cargos: List<CargoFileEntity>, modifier: Modifier = Modifier) {
    var cargoId by remember { mutableStateOf<Long?>(null) }
    var itemId by remember { mutableStateOf<Long?>(null) }
    val cargoItems by db.cargoDao().observeItems(cargoId ?: 0L).collectAsState(initial = emptyList())
    LaunchedEffect(cargoId, cargoItems) {
        if (cargoItems.size == 1) itemId = cargoItems.first().id
        else if (cargoItems.none { it.id == itemId }) itemId = null
    }
    var weight by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var unloading by remember { mutableStateOf("0") }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("ثبت خرید هر ردیف کالا", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        CargoDropdown(cargos.filter { it.arrangement == "PURCHASED" }, cargoId) { cargoId = it; itemId = null }
        CargoItemDropdown(cargoItems, itemId) { itemId = it }
        OutlinedTextField(weight, { weight = it }, label = { Text("وزن خرید (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(price, { price = it }, label = { Text("فی خرید هر کیلوگرم (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(unloading, { unloading = it }, label = { Text("هزینه تخلیه همین کالا (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
        val wGrams = FinancialRules.kilogramsToGrams(weight) ?: 0L
        val p = price.toLongOrNull() ?: 0L
        val u = unloading.toLongOrNull() ?: 0L
        val estimate = runCatching { FinancialRules.purchaseCostRial(wGrams, p, u) }.getOrDefault(0L)
        Text("بهای تمام‌شده برآوردی این کالا: ${estimate} ریال")
        Button(onClick = {
            val cid = cargoId
            val iid = itemId
            val grams = FinancialRules.kilogramsToGrams(weight)
            val unit = price.toLongOrNull()
            val unload = unloading.toLongOrNull()
            if (cid == null || iid == null) message = "پرونده و ردیف کالا را انتخاب کنید."
            else if (grams == null || grams <= 0 || unit == null || unit <= 0 || unload == null || unload < 0) message = "وزن (حداکثر سه رقم اعشار)، فی و هزینه تخلیه را صحیح وارد کنید."
            else scope.launch {
                runCatching {
                    db.operationsDao().recordItemPurchase(cid, iid, grams, unit, unload, "PUR-${System.currentTimeMillis()}")
                }.onSuccess { message = "خرید این کالا ثبت شد."; weight = ""; price = ""; unloading = "0" }
                 .onFailure { message = it.message ?: "خطا در ثبت خرید" }
            }
        }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("ثبت خرید کالا") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        Text("برای هر ردیف کالا یک خرید جداگانه ثبت کنید. ورود موجودی همچنان از فرم باسکول انجام می‌شود.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SalesScreen(db: AppDatabase, people: List<PersonEntity>, cargos: List<CargoFileEntity>, modifier: Modifier = Modifier) {
    var cargoId by remember { mutableStateOf<Long?>(null) }
    var itemId by remember { mutableStateOf<Long?>(null) }
    val cargoItems by db.cargoDao().observeItems(cargoId ?: 0L).collectAsState(initial = emptyList())
    LaunchedEffect(cargoId, cargoItems) { if (cargoItems.size == 1) itemId = cargoItems.first().id else if (cargoItems.none { it.id == itemId }) itemId = null }
    var buyerId by remember { mutableStateOf<Long?>(null) }
    var weight by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var saleNumber by remember { mutableStateOf("F-${System.currentTimeMillis()}") }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("ثبت فاکتور فروش", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        CargoDropdown(cargos, cargoId) { cargoId = it; itemId = null }
        CargoItemDropdown(cargoItems, itemId) { itemId = it }
        PersonDropdown(people, buyerId) { buyerId = it }
        OutlinedTextField(saleNumber, { saleNumber = it }, label = { Text("شماره فاکتور") }, modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(weight, { weight = it }, label = { Text("وزن فروش (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(price, { price = it }, label = { Text("قیمت فروش هر کیلو (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
        val gramsPreview = FinancialRules.kilogramsToGrams(weight) ?: 0L
        val unit = price.toLongOrNull() ?: 0L
        val total = runCatching { FinancialRules.purchaseGoodsAmountRial(gramsPreview, unit) }.getOrDefault(0L)
        Text("مبلغ کل فاکتور: $total ریال")
        Button(onClick = {
            val cid = cargoId
            val bid = buyerId
            val grams = FinancialRules.kilogramsToGrams(weight)
            val pr = price.toLongOrNull()
            if (cid == null || bid == null) message = "پرونده بار و خریدار را انتخاب کنید."
            else if (cargoItems.isNotEmpty() && itemId == null) message = "نوع کالا را انتخاب کنید."
            else if (saleNumber.isBlank() || grams == null || grams <= 0 || pr == null || pr <= 0) message = "شماره، وزن (حداکثر سه رقم اعشار) و قیمت فروش معتبر نیست."
            else scope.launch {
                runCatching {
                    val amount = FinancialRules.purchaseGoodsAmountRial(grams, pr)
                    db.operationsDao().recordSale(
                        SaleEntity(
                            saleNumber = saleNumber.trim(), cargoFileId = cid, buyerPersonId = bid, itemId = itemId,
                            soldWeightGrams = grams, unitPriceRialPerKg = pr,
                            grossAmountRial = amount
                        ),
                        "J-SALE-${System.currentTimeMillis()}", "فروش شماره $saleNumber"
                    )
                }.onSuccess {
                    message = "فاکتور فروش ثبت شد."
                    weight = ""; price = ""; saleNumber = "F-${System.currentTimeMillis()}"
                }.onFailure { message = it.message ?: "خطا در ثبت فروش" }
            }
        }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("ثبت فاکتور و کسر از موجودی") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReturnScreen(db: AppDatabase, modifier: Modifier = Modifier) {
    val sales by db.saleDao().observeSales().collectAsState(initial = emptyList())
    var saleId by remember { mutableStateOf<Long?>(null) }
    var weight by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("برگشت کالا") }
    var message by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("ثبت برگشت از فروش", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = sales.firstOrNull { it.id == saleId }?.saleNumber ?: "انتخاب فاکتور",
                onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth().height(56.dp)
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                sales.forEach { sale ->
                    DropdownMenuItem(text = { Text("${sale.saleNumber} ـ ${sale.grossAmountRial} ریال") },
                        onClick = { saleId = sale.id; expanded = false })
                }
            }
        }
        OutlinedTextField(weight, { weight = it }, label = { Text("وزن برگشتی (کیلوگرم)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(amount, { amount = it }, label = { Text("مبلغ برگشتی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
        OutlinedTextField(note, { note = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth().height(56.dp))
        Button(onClick = {
            val id = saleId
            val grams = FinancialRules.kilogramsToGrams(weight)
            val rial = amount.toLongOrNull()
            if (id == null || grams == null || grams <= 0 || rial == null || rial <= 0) message = "فاکتور، وزن برگشتی (حداکثر سه رقم اعشار) و مبلغ را صحیح وارد کنید."
            else scope.launch {
                runCatching {
                    db.operationsDao().recordSaleReturn(
                        id, grams, rial,
                        "J-RET-${System.currentTimeMillis()}", note
                    )
                }.onSuccess { message = "برگشت ثبت شد؛ موجودی اصلاح شد و مبنای حق‌العمل تغییر نکرد." ; weight = ""; amount = "" }
                 .onFailure { message = it.message ?: "خطا در ثبت برگشت" }
            }
        }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("ثبت برگشت") }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonDropdown(people: List<PersonEntity>, selectedId: Long?, onSelected: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = people.firstOrNull { it.id == selectedId }?.name ?: "انتخاب خریدار",
            onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth(),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            people.forEach { person ->
                DropdownMenuItem(text = { Text(person.name) }, onClick = { onSelected(person.id); expanded = false })
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoneyScreen(db: AppDatabase, people: List<PersonEntity>, cargos: List<CargoFileEntity>, modifier: Modifier = Modifier) {
    var cargoId by remember { mutableStateOf<Long?>(null) }
    var buyerId by remember { mutableStateOf<Long?>(null) }
    var amountPayment by remember { mutableStateOf("") }
    var amountReceipt by remember { mutableStateOf("") }
    var notePayment by remember { mutableStateOf("") }
    var noteReceipt by remember { mutableStateOf("") }
    var accountCode by remember { mutableStateOf("1001") }
    var accountExpanded by remember { mutableStateOf(false) }
    var cargoExpanded by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    val commissionCargos = cargos.filter { it.arrangement == "COMMISSION" }
    val selectedCargo = commissionCargos.firstOrNull { it.id == cargoId }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("دریافت و پرداخت", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("ثبت دریافت از خریدار و پرداخت واقعی به صاحب بار؛ هر عملیات همراه سند حسابداری ثبت می‌شود.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        ExposedDropdownMenuBox(expanded = accountExpanded, onExpandedChange = { accountExpanded = it }) {
            OutlinedTextField(value = if (accountCode == "1001") "صندوق نقدی" else "حساب بانکی", onValueChange = {}, readOnly = true, label = { Text("حساب دریافت / پرداخت") }, modifier = Modifier.menuAnchor().fillMaxWidth(), trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accountExpanded) })
            ExposedDropdownMenu(expanded = accountExpanded, onDismissRequest = { accountExpanded = false }) {
                DropdownMenuItem(text = { Text("صندوق نقدی") }, onClick = { accountCode = "1001"; accountExpanded = false })
                DropdownMenuItem(text = { Text("حساب بانکی") }, onClick = { accountCode = "1002"; accountExpanded = false })
            }
        }
        Spacer(Modifier.height(16.dp))
        Card { Column(Modifier.fillMaxWidth().padding(14.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("پرداخت به صاحب بار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("ابتدا باید صافی نهایی پرونده ثبت شده باشد.", style = MaterialTheme.typography.bodySmall)
            ExposedDropdownMenuBox(expanded = cargoExpanded, onExpandedChange = { cargoExpanded = it }) {
                OutlinedTextField(value = selectedCargo?.let { "${it.fileNumber} ـ ${it.cargoTitle}" } ?: "انتخاب پرونده حق‌العمل‌کاری", onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth(), trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(cargoExpanded) })
                ExposedDropdownMenu(expanded = cargoExpanded, onDismissRequest = { cargoExpanded = false }) {
                    commissionCargos.forEach { c -> DropdownMenuItem(text = { Text("${c.fileNumber} ـ ${c.cargoTitle}") }, onClick = { cargoId = c.id; cargoExpanded = false }) }
                }
            }
            OutlinedTextField(amountPayment, { amountPayment = it }, label = { Text("مبلغ پرداخت (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(notePayment, { notePayment = it }, label = { Text("شرح پرداخت") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                val id = cargoId; val amount = amountPayment.toLongOrNull()
                if (id == null || amount == null || amount <= 0) message = "پرونده و مبلغ پرداخت را صحیح انتخاب کنید."
                else scope.launch { runCatching { db.operationsDao().recordOwnerPayment(id, amount, accountCode, notePayment, "PAY-${System.currentTimeMillis()}") }
                    .onSuccess { message = "پرداخت صاحب بار ثبت شد و از مانده بدهی کسر گردید."; amountPayment = ""; notePayment = "" }
                    .onFailure { message = it.message ?: "خطا در ثبت پرداخت" } }
            }, modifier = Modifier.fillMaxWidth()) { Text("ثبت پرداخت صاحب بار") }
        } }
        Spacer(Modifier.height(14.dp))
        Card { Column(Modifier.fillMaxWidth().padding(14.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("دریافت از خریدار", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            PersonDropdown(people, buyerId) { buyerId = it }
            OutlinedTextField(amountReceipt, { amountReceipt = it }, label = { Text("مبلغ دریافتی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(noteReceipt, { noteReceipt = it }, label = { Text("شرح دریافت") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                val id = buyerId; val amount = amountReceipt.toLongOrNull()
                if (id == null || amount == null || amount <= 0) message = "خریدار و مبلغ دریافتی را صحیح انتخاب کنید."
                else scope.launch { runCatching { db.operationsDao().recordBuyerReceipt(id, amount, accountCode, noteReceipt, "REC-${System.currentTimeMillis()}") }
                    .onSuccess { message = "دریافت از خریدار ثبت شد و مانده دریافتنی کاهش یافت."; amountReceipt = ""; noteReceipt = "" }
                    .onFailure { message = it.message ?: "خطا در ثبت دریافت" } }
            }, modifier = Modifier.fillMaxWidth()) { Text("ثبت دریافت از خریدار") }
        } }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp))
        Text("حساب‌ها: ۱۰۰۱ صندوق نقدی، ۱۰۰۲ بانک. چک‌های وصول‌نشده در این نسخه به‌عنوان وجه نقد ثبت نمی‌شوند.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettlementScreen(db: AppDatabase, cargos: List<CargoFileEntity>, modifier: Modifier = Modifier) {
    val commissionCargos = cargos.filter { it.arrangement == "COMMISSION" }
    var cargoId by remember { mutableStateOf<Long?>(null) }
    var freight by remember { mutableStateOf("") }
    var advance by remember { mutableStateOf("") }
    var manualCommission by remember { mutableStateOf("") }
    var deductions by remember { mutableStateOf("0") }
    var deductionNote by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    val selectedCargo = commissionCargos.firstOrNull { it.id == cargoId }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("صافی و تسویه صاحب بار", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("فقط پرونده‌های حق‌العمل‌کاری در این بخش نمایش داده می‌شوند.", style = MaterialTheme.typography.bodySmall)
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = selectedCargo?.let { "${it.fileNumber} ـ ${it.cargoTitle}" } ?: "انتخاب پرونده حق‌العمل‌کاری",
                onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth().height(56.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                commissionCargos.forEach { c ->
                    DropdownMenuItem(text = { Text("${c.fileNumber} ـ ${c.cargoTitle}") }, onClick = { cargoId = c.id; expanded = false; message = "" })
                }
            }
        }
        if (selectedCargo != null) {
            Text("روش حق‌العمل: ${if (selectedCargo.commissionMethod == "MANUAL") "مبلغ ثابت" else "درصدی"}؛ ${if (selectedCargo.commissionMethod == "MANUAL") selectedCargo.commissionManualRial.toString() + " ریال" else (selectedCargo.commissionRateBasisPoints / 100.0).toString() + "%"}")
            if (selectedCargo.commissionMethod == "MANUAL") {
                OutlinedTextField(manualCommission, { manualCommission = it }, label = { Text("مبلغ حق‌العمل (ریال؛ خالی = مبلغ تعریف‌شده پرونده)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
            }
            OutlinedTextField(freight, { freight = it }, label = { Text("کرایه مقصد پرداخت‌شده توسط مجموعه (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
            Button(onClick = {
                val id = cargoId
                val amount = freight.toLongOrNull()
                if (id == null || amount == null || amount <= 0) message = "مبلغ کرایه مقصد را صحیح وارد کنید."
                else scope.launch {
                    runCatching { db.operationsDao().recordDestinationFreight(id, amount, "کرایه مقصد", "FRT-${System.currentTimeMillis()}") }
                        .onSuccess { message = "کرایه مقصد در پرونده ثبت شد و در صافی کسر می‌شود."; freight = "" }
                        .onFailure { message = it.message ?: "خطا در ثبت کرایه" }
                }
            }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("ثبت کرایه مقصد برای کسر از صافی") }
            OutlinedTextField(advance, { advance = it }, label = { Text("مبلغ پیش‌پرداخت صاحب بار (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
            Button(onClick = {
                val id = cargoId
                val amount = advance.toLongOrNull()
                if (id == null || amount == null || amount <= 0) message = "مبلغ پیش‌پرداخت را صحیح وارد کنید."
                else scope.launch {
                    runCatching { db.operationsDao().recordOwnerAdvance(id, amount, "پیش‌پرداخت صاحب بار", "ADV-${System.currentTimeMillis()}") }
                        .onSuccess { message = "پیش‌پرداخت ثبت شد و از مانده صاحب بار کسر می‌شود."; advance = "" }
                        .onFailure { message = it.message ?: "خطا در ثبت پیش‌پرداخت" }
                }
            }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("ثبت پیش‌پرداخت") }
            OutlinedTextField(deductions, { deductions = it }, label = { Text("سایر کسورات توافقی (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().height(56.dp))
            OutlinedTextField(deductionNote, { deductionNote = it }, label = { Text("شرح کسورات") }, modifier = Modifier.fillMaxWidth().height(56.dp))
            Button(onClick = {
                val id = cargoId
                val deduction = deductions.toLongOrNull()
                val commission = manualCommission.takeIf { it.isNotBlank() }?.toLongOrNull()
                if (id == null || deduction == null || deduction < 0 || (manualCommission.isNotBlank() && commission == null)) message = "مبالغ واردشده معتبر نیستند."
                else scope.launch {
                    runCatching { db.operationsDao().closeOwnerSettlement(id, commission, deduction, deductionNote, "SET-${System.currentTimeMillis()}") }
                        .onSuccess { message = "صافی نهایی ثبت شد. مبلغ قابل پرداخت در سند حسابداری ثبت گردید."; deductions = "0"; deductionNote = "" }
                        .onFailure { message = it.message ?: "خطا در ثبت صافی" }
                }
            }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("محاسبه و ثبت صافی نهایی") }
        }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
        Text("قاعده قطعی نسخه ۱.۲: برگشت از فروش از مبلغ فروش خالص صاحب بار کسر می‌شود، اما مبنای حق‌العمل همان فروش اولیه باقی می‌ماند و با برگشت کاهش پیدا نمی‌کند.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TreasuryScreen(db: AppDatabase, people: List<PersonEntity>, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    val checks by db.operationsDao().observeChecks().collectAsState(initial = emptyList())
    val balances by db.operationsDao().observeAccountBalances().collectAsState(initial = emptyList())
    var side by remember { mutableStateOf("RECEIVED") }
    var personId by remember { mutableStateOf<Long?>(null) }
    var number by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var from by remember { mutableStateOf("1001") }
    var to by remember { mutableStateOf("1002") }
    var transferAmount by remember { mutableStateOf("") }
    var transferNote by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var personExpanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("خزانه، چک‌ها و مانده حساب‌ها", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("چک ثبت‌شده تا زمان وصول یا پرداخت قطعی، موجودی نقد و بانک محسوب نمی‌شود.", style = MaterialTheme.typography.bodySmall)
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text("ثبت چک", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(side == "RECEIVED", { side = "RECEIVED" }); Text("چک دریافتی")
            Spacer(Modifier.width(14.dp))
            RadioButton(side == "ISSUED", { side = "ISSUED" }); Text("چک صادره")
        }
        ExposedDropdownMenuBox(expanded = personExpanded, onExpandedChange = { personExpanded = it }) {
            OutlinedTextField(value = people.firstOrNull { it.id == personId }?.name ?: "انتخاب شخص", onValueChange = {}, readOnly = true,
                label = { Text(if (side == "RECEIVED") "صادرکننده چک" else "ذی‌نفع چک") }, modifier = Modifier.menuAnchor().fillMaxWidth())
            ExposedDropdownMenu(expanded = personExpanded, onDismissRequest = { personExpanded = false }) {
                people.forEach { person -> DropdownMenuItem(text = { Text(person.name) }, onClick = { personId = person.id; personExpanded = false }) }
            }
        }
        OutlinedTextField(number, { number = it }, label = { Text("شماره چک") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bank, { bank = it }, label = { Text("نام بانک") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(branch, { branch = it }, label = { Text("شعبه (اختیاری)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(amount, { amount = it }, label = { Text("مبلغ چک (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(due, { due = it }, label = { Text("تاریخ سررسید شمسی؛ نمونه ۱۴۰۵/۰۲/۱۵") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(note, { note = it }, label = { Text("شرح (اختیاری)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val pid = personId; val value = amount.toLongOrNull()
            if (pid == null || value == null || value <= 0 || number.isBlank() || bank.isBlank() || due.isBlank()) message = "اطلاعات چک را کامل و صحیح وارد کنید."
            else scope.launch { runCatching { db.operationsDao().registerCheck(side, number, bank, branch, pid, value, due, note) }
                .onSuccess { message = "چک ثبت شد؛ هنوز در مانده نقد و بانک منظور نشده است."; number=""; bank=""; branch=""; amount=""; due=""; note="" }
                .onFailure { message = it.message ?: "خطا در ثبت چک" } }
        }, modifier = Modifier.fillMaxWidth()) { Text("ثبت چک") }
        HorizontalDivider(Modifier.padding(vertical = 14.dp))
        Text("چک‌های ثبت‌شده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        checks.forEach { check ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("${if (check.side == "RECEIVED") "دریافتی" else "صادره"} · ${check.checkNumber} · ${check.amountRial} ریال", fontWeight = FontWeight.SemiBold)
                    Text("${check.bankName} · سررسید ${check.dueDateJalali} · ${when(check.status) { "REGISTERED" -> "در انتظار تعیین تکلیف"; "CLEARED" -> "وصول/پرداخت‌شده"; "BOUNCED" -> "برگشتی"; else -> "نامشخص" }}", style = MaterialTheme.typography.bodySmall)
                    if (check.status == "REGISTERED") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { scope.launch { runCatching { db.operationsDao().clearCheck(check.id, "CHK-${System.currentTimeMillis()}") }.onSuccess { message = "وصول/پرداخت چک ثبت شد." }.onFailure { message = it.message ?: "خطا" } } }) { Text(if (check.side == "RECEIVED") "ثبت وصول" else "ثبت پرداخت") }
                        OutlinedButton(onClick = { scope.launch { runCatching { db.operationsDao().markCheckBounced(check.id) }.onSuccess { message = "چک برگشتی ثبت شد؛ اثری بر موجودی نقد ندارد." }.onFailure { message = it.message ?: "خطا" } } }) { Text("برگشتی") }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 14.dp))
        Text("انتقال داخلی صندوق و بانک", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(from == "1001", { from = "1001"; to = "1002" }); Text("از صندوق")
            RadioButton(from == "1002", { from = "1002"; to = "1001" }); Text("از بانک")
        }
        Text("مقصد: ${if (to == "1001") "صندوق" else "بانک"}")
        OutlinedTextField(transferAmount, { transferAmount = it }, label = { Text("مبلغ انتقال (ریال)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(transferNote, { transferNote = it }, label = { Text("شرح انتقال") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val value = transferAmount.toLongOrNull()
            if (value == null || value <= 0) message = "مبلغ انتقال معتبر نیست."
            else scope.launch { runCatching { db.operationsDao().transferBetweenAccounts(from, to, value, transferNote, "TRF-${System.currentTimeMillis()}") }
                .onSuccess { message = "انتقال داخلی ثبت شد؛ درآمد یا هزینه شناسایی نشد."; transferAmount = ""; transferNote = "" }
                .onFailure { message = it.message ?: "خطا در انتقال" } }
        }, modifier = Modifier.fillMaxWidth()) { Text("ثبت انتقال داخلی") }
        HorizontalDivider(Modifier.padding(vertical = 14.dp))
        Text("مانده حساب‌ها بر اساس اسناد حسابداری", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        (listOf("1001" to "صندوق نقدی", "1002" to "بانک") ).forEach { (code, title) ->
            val balance = balances.firstOrNull { it.accountCode == code }?.balanceRial ?: 0L
            ListItem(headlineContent = { Text(title) }, supportingContent = { Text("کد $code") }, trailingContent = { Text("$balance ریال", fontWeight = FontWeight.Bold) })
        }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 10.dp))
    }
}


@Composable
private fun FinancialReportsScreen(db: AppDatabase, people: List<PersonEntity>, cargos: List<CargoFileEntity>, modifier: Modifier = Modifier) {
    val reportDao = db.financialReportsDao()
    val trial by reportDao.observeTrialBalance().collectAsState(initial = emptyList())
    val accounts by reportDao.observeAccounts().collectAsState(initial = emptyList())
    val partyBalances by reportDao.observePartyBalances().collectAsState(initial = emptyList())
    val itemProfit by reportDao.observeItemProfit().collectAsState(initial = emptyList())
    var accountCode by remember { mutableStateOf("1001") }
    var personId by remember { mutableStateOf<Long?>(null) }
    val ledger by remember(accountCode) { reportDao.observeLedger(accountCode) }.collectAsState(initial = emptyList())
    val personLedger by remember(personId) { personId?.let { reportDao.observePersonLedger(it) } ?: kotlinx.coroutines.flow.flowOf(emptyList<PersonLedgerRow>()) }.collectAsState(initial = emptyList())
    var accountMenu by remember { mutableStateOf(false) }
    var personMenu by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("گزارش‌های مالی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("تمام مبالغ به ریال است. ترازها از اسناد حسابداری ثبت‌شده استخراج می‌شوند.", style = MaterialTheme.typography.bodySmall)
        HorizontalDivider(Modifier.padding(vertical = 10.dp))
        Text("سود ناخالص و بهای تمام‌شده به تفکیک کالا", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        itemProfit.forEach { row ->
            val netSales = row.grossSalesRial - row.returnedSalesRial
            val profit = netSales - row.costOfGoodsSoldRial
            ListItem(
                headlineContent = { Text("${row.itemName} · پرونده ${row.cargoFileNumber}") },
                supportingContent = { Text("فروش خالص: $netSales ریال · بهای کالای فروش‌رفته: ${row.costOfGoodsSoldRial} ریال") },
                trailingContent = { Text("سود ناخالص: ${profit} ریال", fontWeight = FontWeight.Bold, color = if (profit >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error) }
            )
            HorizontalDivider()
        }
        if (itemProfit.isEmpty()) Text("هنوز ردیف کالای خریداری‌شده‌ای برای گزارش وجود ندارد.")
        HorizontalDivider(Modifier.padding(vertical = 10.dp))
        Text("تراز آزمایشی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val totalDebit = trial.sumOf { it.debitRial }
        val totalCredit = trial.sumOf { it.creditRial }
        trial.forEach { row ->
            val net = row.debitRial - row.creditRial
            ListItem(
                headlineContent = { Text("${row.accountCode} ـ ${row.accountTitle}") },
                supportingContent = { Text("${accountTypeTitle(row.accountType)} · بدهکار: ${row.debitRial} · بستانکار: ${row.creditRial}") },
                trailingContent = { Text(if (net >= 0) "${net} بدهکار" else "${-net} بستانکار", style = MaterialTheme.typography.labelMedium) }
            )
            HorizontalDivider()
        }
        ListItem(headlineContent = { Text("جمع گردش") }, supportingContent = { Text("بدهکار: $totalDebit ریال") }, trailingContent = { Text("بستانکار: $totalCredit ریال", fontWeight = FontWeight.Bold) })
        Text(if (totalDebit == totalCredit) "تراز آزمایشی متوازن است." else "هشدار: جمع بدهکار و بستانکار برابر نیست.", color = if (totalDebit == totalCredit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text("فهرست بدهکاران و بستانکاران", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        partyBalances.forEach { item ->
            val side = if (item.balanceRial > 0) "بدهکار" else "بستانکار"
            ListItem(
                headlineContent = { Text(item.personName) },
                supportingContent = { Text("${item.accountCode} ـ ${item.accountTitle}") },
                trailingContent = { Text("${kotlin.math.abs(item.balanceRial)} ریال $side", fontWeight = FontWeight.SemiBold) }
            )
            HorizontalDivider()
        }
        if (partyBalances.isEmpty()) Text("مانده تفصیلی بدهکار یا بستانکار ثبت‌شده‌ای وجود ندارد.")
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text("دفتر کل / گردش حساب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Box {
            OutlinedButton(onClick = { accountMenu = true }) { Text(accounts.firstOrNull { it.code == accountCode }?.let { "${it.code} ـ ${it.title}" } ?: accountCode) }
            DropdownMenu(expanded = accountMenu, onDismissRequest = { accountMenu = false }) {
                accounts.forEach { a -> DropdownMenuItem(text = { Text("${a.code} ـ ${a.title}") }, onClick = { accountCode = a.code; accountMenu = false }) }
            }
        }
        val runningBalances = remember(accountCode, ledger) {
            var balance = 0L
            ledger.map { row -> balance += row.debitRial - row.creditRial; balance }
        }
        ledger.forEachIndexed { index, row ->
            val runningBalance = runningBalances[index]
            ListItem(
                headlineContent = { Text(row.description) },
                supportingContent = { Text("${row.entryNumber} · ${java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale("fa")).format(java.util.Date(row.occurredAt))} · بدهکار ${row.debitRial} / بستانکار ${row.creditRial}") },
                trailingContent = { Text("مانده $runningBalance", style = MaterialTheme.typography.labelSmall) }
            )
            HorizontalDivider()
        }
        if (ledger.isEmpty()) Text("برای این حساب هنوز گردش ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        Text("دفتر معین اشخاص", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Box {
            OutlinedButton(onClick = { personMenu = true }) { Text(people.firstOrNull { it.id == personId }?.name ?: "انتخاب شخص") }
            DropdownMenu(expanded = personMenu, onDismissRequest = { personMenu = false }) {
                people.forEach { p -> DropdownMenuItem(text = { Text(p.name) }, onClick = { personId = p.id; personMenu = false }) }
            }
        }
        if (personId != null) {
            val personRunningBalances = remember(personId, personLedger) {
                val balances = mutableMapOf<String, Long>()
                personLedger.map { row ->
                    val next = (balances[row.accountCode] ?: 0L) + row.debitRial - row.creditRial
                    balances[row.accountCode] = next
                    next
                }
            }
            personLedger.forEachIndexed { index, row ->
                val personBalance = personRunningBalances[index]
                ListItem(
                    headlineContent = { Text("${row.accountCode} ـ ${row.accountTitle}") },
                    supportingContent = { Text("${row.description} · ${row.entryNumber}") },
                    trailingContent = { Text("مانده این حساب $personBalance ریال", style = MaterialTheme.typography.labelSmall) }
                )
                HorizontalDivider()
            }
            personLedger.groupBy { it.accountCode }.forEach { (code, rows) ->
                val balance = rows.sumOf { it.debitRial - it.creditRial }
                Text("حساب $code ـ ${rows.first().accountTitle}: ${if (balance >= 0) "$balance بدهکار" else "${-balance} بستانکار"} ریال", fontWeight = FontWeight.Bold)
            }
            if (personLedger.isEmpty()) Text("گردش تفصیلی ثبت‌شده‌ای برای این شخص وجود ندارد.")
        } else Text("برای مشاهده گردش تفصیلی، شخص را انتخاب کنید.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("توجه: اسناد قدیمی که در نسخه‌های قبل تفصیل شخص نداشتند، فقط در دفتر کل دیده می‌شوند؛ گزارش تفصیلی آن‌ها ممکن است کامل نباشد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExtendedFinanceScreen(db: AppDatabase, people: List<PersonEntity>, mode: String, modifier: Modifier = Modifier) {
    val dao = db.extendedFinanceDao()
    val scope = rememberCoroutineScope()
    var rightMenuExpanded by remember { mutableStateOf(false) }
    var leftMenuExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("عمومی") }
    var account by remember { mutableStateOf("1001") }
    var personId by remember { mutableStateOf(people.firstOrNull()?.id ?: 0L) }
    var role by remember { mutableStateOf("BUYER") }
    var bankName by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var iban by remember { mutableStateOf("") }
    var capitalShare by remember { mutableStateOf("0") }
    var profitShare by remember { mutableStateOf("0") }
    var status by remember { mutableStateOf("") }
    val expenses by dao.observeExpenses().collectAsState(initial = emptyList())
    val banks by dao.observeBankAccounts().collectAsState(initial = emptyList())
    val context = LocalContext.current

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(when(mode) { "EXPENSE" -> "ثبت هزینه و سند حسابداری"; "PARTNER" -> "آورده و برداشت شرکا"; "BANK" -> "تعریف حساب بانکی"; else -> "نقش و اطلاعات تکمیلی اشخاص" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        when (mode) {
            "EXPENSE" -> {
                OutlinedTextField(title, { title = it }, label = { Text("عنوان هزینه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(group, { group = it }, label = { Text("گروه هزینه") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("مبلغ به ریال") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = account == "1001", onClick = { account = "1001" }, label = { Text("صندوق") })
                    FilterChip(selected = account == "1002", onClick = { account = "1002" }, label = { Text("بانک") })
                }
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    val value = amount.toLongOrNull() ?: 0L
                    if (title.isBlank() || value <= 0) status = "عنوان و مبلغ معتبر وارد کنید."
                    else scope.launch {
                        runCatching { dao.addExpense(ExpenseRecordEntity(expenseGroup = group, title = title, amountRial = value, paymentAccountCode = account), "EXP-${System.currentTimeMillis()}") }
                            .onSuccess { status = "هزینه و سند حسابداری ثبت شد."; title = ""; amount = "" }
                            .onFailure { status = it.message ?: "ثبت هزینه ناموفق بود." }
                    }
                }) { Text("ثبت هزینه و ثبت خودکار سند") }
                Text("هزینه‌های ثبت‌شده: ${expenses.size}", fontWeight = FontWeight.Bold)
                expenses.take(30).forEach { item -> ListItem(headlineContent = { Text(item.title) }, supportingContent = { Text("${item.expenseGroup} • ${item.amountRial} ریال") }) }
            }
            "PARTNER" -> {
                if (people.isEmpty()) Text("ابتدا شخص موردنظر را در بخش اشخاص ثبت کنید.") else {
                    PersonPicker(people, personId) { personId = it }
                    OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("مبلغ ریال") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = group == "آورده", onClick = { group = "آورده" }, label = { Text("آورده شریک") })
                        FilterChip(selected = group == "برداشت", onClick = { group = "برداشت" }, label = { Text("برداشت شریک") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = account == "1001", onClick = { account = "1001" }, label = { Text("صندوق") })
                        FilterChip(selected = account == "1002", onClick = { account = "1002" }, label = { Text("بانک") })
                    }
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        val value = amount.toLongOrNull() ?: 0L
                        if (personId <= 0 || value <= 0) status = "شریک و مبلغ معتبر انتخاب کنید."
                        else scope.launch {
                            runCatching { dao.addShareholderCapital(ShareholderTransactionEntity(personId = personId, transactionType = if (group == "برداشت") "WITHDRAWAL" else "CONTRIBUTION", amountRial = value, accountCode = account), "SH-${System.currentTimeMillis()}") }
                                .onSuccess { status = "سند آورده/برداشت شریک ثبت شد."; amount = "" }
                                .onFailure { status = it.message ?: "ثبت ناموفق بود." }
                        }
                    }) { Text("ثبت عملیات و سند حسابداری") }
                    Divider()
                    Text("تعریف درصد سهم شریک", fontWeight = FontWeight.Bold)
                    OutlinedTextField(capitalShare, { capitalShare = it.filter(Char::isDigit) }, label = { Text("درصد سهم سرمایه (۰ تا ۱۰۰)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(profitShare, { profitShare = it.filter(Char::isDigit) }, label = { Text("درصد سهم سود و زیان (۰ تا ۱۰۰)") }, modifier = Modifier.fillMaxWidth())
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        val c = capitalShare.toIntOrNull() ?: -1; val p = profitShare.toIntOrNull() ?: -1
                        if (c !in 0..100 || p !in 0..100) status = "درصدها باید بین صفر تا صد باشند."
                        else scope.launch { runCatching { dao.insertShareholderProfile(ShareholderProfileEntity(personId = personId, capitalShareBasisPoints = c * 100, profitShareBasisPoints = p * 100)) }.onSuccess { status = "درصد سهم ذخیره شد." }.onFailure { status = it.message ?: "ذخیره ناموفق بود." } }
                    }) { Text("ذخیره درصد سهم") }
                    Text("تخصیص سود و زیان دوره‌ای باید پس از بستن دوره و تأیید سود قابل تقسیم انجام شود؛ این فرم آن را خودکار ثبت نمی‌کند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            "BANK" -> {
                OutlinedTextField(title, { title = it }, label = { Text("عنوان حساب (مثلاً بانک ملت جاری)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bankName, { bankName = it }, label = { Text("نام بانک") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(accountNumber, { accountNumber = it }, label = { Text("شماره حساب") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(iban, { iban = it }, label = { Text("شماره شبا") }, modifier = Modifier.fillMaxWidth())
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    if (title.isBlank() || bankName.isBlank() || accountNumber.isBlank()) status = "عنوان، بانک و شماره حساب الزامی است."
                    else scope.launch { runCatching { dao.insertBankAccount(BankAccountEntity(title = title, bankName = bankName, accountOwner = "", accountNumber = accountNumber, iban = iban, ledgerAccountCode = "1002")) }.onSuccess { status = "حساب بانکی ثبت شد."; title = ""; bankName = ""; accountNumber = ""; iban = "" }.onFailure { status = "شماره حساب تکراری یا اطلاعات نامعتبر است." } }
                }) { Text("ثبت حساب بانکی") }
                banks.forEach { ListItem(headlineContent = { Text(it.title) }, supportingContent = { Text("${it.bankName} • ${it.accountNumber} • شبا ${it.iban}") }) }
                Text("در این مرحله حساب‌های بانکی مستقل تعریف می‌شوند، اما گردش هر حساب هنوز به تفکیک دفتر معین بانکی پیاده‌سازی نشده است.", style = MaterialTheme.typography.bodySmall)
            }
            else -> {
                if (people.isEmpty()) Text("ابتدا شخص را ثبت کنید.") else {
                    PersonPicker(people, personId) { personId = it }
                    Text("نقش شخص")
                    listOf("OWNER" to "صاحب بار", "BUYER" to "خریدار", "DRIVER" to "راننده", "PARTNER" to "شریک", "SUPPLIER" to "فروشنده").forEach { (key, label) ->
                        FilterChip(selected = role == key, onClick = { role = key }, label = { Text(label) })
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("آدرس") }, modifier = Modifier.fillMaxWidth())
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        if (personId <= 0) status = "شخص را انتخاب کنید."
                        else scope.launch { runCatching { dao.addPersonRole(PersonRoleEntity(personId = personId, role = role, address = title)) }.onSuccess { status = "نقش شخص ثبت شد."; title = "" }.onFailure { status = it.message ?: "ثبت ناموفق بود." } }
                    }) { Text("ثبت نقش و اطلاعات تکمیلی") }
                }
            }
        }
        if (status.isNotBlank()) Text(status, color = if (status.contains("ناموفق") || status.contains("معتبر") || status.contains("الزامی")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonPicker(people: List<PersonEntity>, selectedId: Long, onSelected: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = people.firstOrNull { it.id == selectedId }?.name ?: "انتخاب شخص"
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value = selectedName, onValueChange = {}, readOnly = true, label = { Text("شخص") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            people.forEach { p -> DropdownMenuItem(text = { Text(p.name) }, onClick = { onSelected(p.id); expanded = false }) }
        }
    }
}
