package ua.kpi.energyforecast.rgr.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import ua.kpi.energyforecast.rgr.domain.*
import ua.kpi.energyforecast.rgr.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

fun energy(value: Double) = String.format(Locale.forLanguageTag("uk-UA"), "%.2f", value)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyApp(vm: EnergyViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    var editing by remember { mutableStateOf<EnergyObject?>(null) }
    var showForm by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar={ TopAppBar(title={ Text("EnergyForecast") }, navigationIcon={
        if(entry?.destination?.route != "catalog") TextButton({ nav.popBackStack() }) { Text("Назад") }
    }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if(state.loading || state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.fatal?.let { Text(it, color=MaterialTheme.colorScheme.error, modifier=Modifier.padding(16.dp)) }
            state.message?.let { message ->
                Surface(color=MaterialTheme.colorScheme.secondaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) { Text(message); TextButton(vm::dismiss) { Text("Закрити повідомлення") } }
                }
            }
            NavHost(nav, startDestination="catalog", modifier=Modifier.weight(1f)) {
                composable("catalog") {
                    Catalog(state.objects, { id -> nav.navigate("object/$id") }, { editing=null; showForm=true })
                }
                composable("object/{id}") { back ->
                    val obj=state.objects.find { it.id==back.arguments?.getString("id") }
                    if(obj!=null) Page {
                        Text(obj.name, style=MaterialTheme.typography.headlineMedium)
                        Text("${obj.type} · ${obj.address.ifBlank { "Адресу не вказано" }}")
                        Text("Збережено показників: ${state.readings.count { it.objectId==obj.id }}")
                        OutlinedButton({ editing=obj; showForm=true }) { Text("Редагувати об’єкт") }
                        listOf("readings" to "Показники", "forecast" to "Прогноз", "analytics" to "Аналітика", "documents" to "Документи та звіт").forEach { (route,label) ->
                            Button({ nav.navigate("$route/${obj.id}") }, Modifier.fillMaxWidth()) { Text(label) }
                        }
                    } else Text("Об’єкт недоступний.")
                }
                listOf("readings","forecast","analytics","documents").forEach { route ->
                    composable("$route/{id}") { back ->
                        val obj=state.objects.find { it.id==back.arguments?.getString("id") }
                        if(obj!=null) {
                            val readings=state.readings.filter { it.objectId==obj.id }.map { it.domain() }
                            when(route) {
                                "readings" -> ReadingsScreen(obj,readings,vm,state.busy)
                                "forecast" -> ForecastScreen(obj,vm)
                                "analytics" -> AnalyticsScreen(obj,readings,state.readings.map { it.domain() })
                                "documents" -> DocumentsScreen(obj,readings,vm)
                            }
                        } else Text("Об’єкт недоступний.")
                    }
                }
            }
        }
    }
    if(showForm) ObjectForm(editing, { showForm=false }) { obj -> vm.saveObject(obj); showForm=false }
}

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
}

@Composable
private fun Catalog(objects: List<EnergyObject>, select: (String)->Unit, add: ()->Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("") }
    var reverse by rememberSaveable { mutableStateOf(false) }
    Page {
        Text("Енергетичні об’єкти",style=MaterialTheme.typography.headlineSmall)
        Text("Оберіть об’єкт, додайте добові витрати й отримайте прогноз.")
        Button(add) { Text("Додати об’єкт") }
        OutlinedTextField(search,{search=it},label={Text("Пошук за назвою або адресою")},modifier=Modifier.fillMaxWidth())
        FlowTypes(type,{type=it})
        TextButton({reverse=!reverse}) { Text(if(reverse) "Сортування: Я–А" else "Сортування: А–Я") }
        val selected=objects.filter { (type.isEmpty() || it.type==type) && (it.name.contains(search,true)||it.address.contains(search,true)) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }).let { if(reverse) it.reversed() else it }
        if(selected.isEmpty()) Text(if(objects.isEmpty()) "Каталог порожній. Створіть перший об’єкт." else "За цими умовами нічого не знайдено.")
        selected.forEach { obj ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) {
                Text(obj.name,style=MaterialTheme.typography.titleLarge); Text(obj.type); Text(obj.address)
                TextButton({select(obj.id)}) { Text("Відкрити ${obj.name}") }
            } }
        }
    }
}

@Composable
private fun FlowTypes(type:String, change:(String)->Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        FilterChip(type.isEmpty(),{change("")},{Text("Усі")})
        OBJECT_TYPES.forEach { value -> FilterChip(type==value,{change(value)},{Text(value)}) }
    }
}

@Composable
private fun ObjectForm(existing: EnergyObject?, dismiss: ()->Unit, save:(EnergyObject)->Unit) {
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var address by rememberSaveable(existing?.id) { mutableStateOf(existing?.address.orEmpty()) }
    var type by rememberSaveable(existing?.id) { mutableStateOf(existing?.type ?: OBJECT_TYPES.first()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest=dismiss,title={Text(if(existing==null) "Новий об’єкт" else "Редагування об’єкта")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name,{name=it},label={Text("Назва об’єкта")})
            OutlinedTextField(address,{address=it},label={Text("Адреса")})
            OBJECT_TYPES.forEach { value -> FilterChip(type==value,{type=value},{Text(value)}) }
            error?.let { Text(it,color=MaterialTheme.colorScheme.error) }
        }
    },confirmButton={TextButton({
        runCatching { if(existing==null) EnergyObject(name=name.trim(),type=type,address=address.trim()) else existing.copy(name=name.trim(),type=type,address=address.trim()) }
            .onSuccess(save).onFailure { error=it.message }
    }){Text("Зберегти об’єкт")}},dismissButton={TextButton(dismiss){Text("Скасувати")}})
}

@Composable
private fun ReadingsScreen(obj:EnergyObject, readings:List<EnergyReading>, vm:EnergyViewModel, busy:Boolean) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var date by rememberSaveable(obj.id) { mutableStateOf(LocalDate.now().toString()) }
    var kwh by rememberSaveable(obj.id) { mutableStateOf("") }
    var from by rememberSaveable(obj.id) { mutableStateOf("") }
    var to by rememberSaveable(obj.id) { mutableStateOf("") }
    var highest by rememberSaveable { mutableStateOf(false) }
    var exportFormat by remember { mutableStateOf(ReadingFormat.CSV) }
    val import=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if(uri!=null) scope.launch {
            try {
                val rows=withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)!!.use(ReadingFiles::read) }
                vm.importText(ReadingFiles.encode(rows,ReadingFormat.JSON))
            } catch(e:Exception) { vm.error(e.message ?: "Файл недоступний.") }
        }
    }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if(uri!=null) scope.launch {
            try {
                val snapshot=readings.toList(); val format=exportFormat
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri,"wt")!!.bufferedWriter(Charsets.UTF_8).use { it.write(ReadingFiles.encode(snapshot,format)) } }
                vm.error("Експортовано ${snapshot.size} записів.")
            } catch(e:Exception) { vm.error("Експорт не виконано: ${e.message}") }
        }
    }
    Page {
        Text("Показники · ${obj.name}",style=MaterialTheme.typography.headlineSmall)
        Text("Добове споживання, кВт·год. Вводьте витрати за добу, а не накопичувальний показ лічильника.")
        OutlinedTextField(date,{date=it},label={Text("Дата РРРР-ММ-ДД")},modifier=Modifier.fillMaxWidth())
        OutlinedTextField(kwh,{kwh=it},label={Text("Споживання, кВт·год")},modifier=Modifier.fillMaxWidth())
        Button({ val value=kwh.replace(',','.').toDoubleOrNull(); if(value==null) vm.error("Введіть числове значення кВт·год.") else vm.addReading(obj.id,date,value) },enabled=!busy) { Text("Зберегти показник") }
        Text("Імпорт: створіть об’єкти за назвами з файла. Конфлікт скасовує весь пакет; тотожний повтор не додає дубліката.")
        OutlinedButton({import.launch(arrayOf("text/*","application/json","application/octet-stream"))},enabled=!busy){Text("Імпорт CSV / JSON")}
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton({exportFormat=ReadingFormat.CSV; export.launch("energy.csv")}){Text("Експорт CSV")}
            OutlinedButton({exportFormat=ReadingFormat.JSON; export.launch("energy.json")}){Text("Експорт JSON")}
        }
        Text("Локальний FastAPI: симульовані добові витрати, не дані реального лічильника.")
        Button({vm.sync(obj.id)},enabled=!busy){Text("Отримати демодані API")}
        DateFilter(from,to,{from=it},{to=it})
        TextButton({highest=!highest}){Text(if(highest) "Сортування: споживання" else "Сортування: дата")}
        val filtered=filter(readings,from,to,highest)
        if(filtered==null) Text("Некоректний діапазон дат.",color=MaterialTheme.colorScheme.error)
        else {
            Text("Історія: ${filtered.size} записів")
            if(filtered.isEmpty()) Text("Немає збережених показників у цьому діапазоні.")
            filtered.forEach { row ->
                Card(Modifier.fillMaxWidth()) { Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween) {
                    Column { Text(row.date.toString()); Text("${energy(row.kwh)} кВт·год") }
                    TextButton({vm.deleteReading(obj.id,row.date.toString())},enabled=!busy){Text("Видалити")}
                } }
            }
        }
    }
}

fun filter(rows:List<EnergyReading>,from:String,to:String,highest:Boolean=false):List<EnergyReading>? = runCatching {
    ReadingFilter(from=from.takeIf { it.isNotBlank() }?.let(::readingDate),to=to.takeIf { it.isNotBlank() }?.let(::readingDate),sort=if(highest) ReadingSort.HIGHEST else ReadingSort.RECENT).select(rows)
}.getOrNull()

@Composable
fun DateFilter(from:String,to:String,changeFrom:(String)->Unit,changeTo:(String)->Unit) {
    Text("Період (порожнє поле — без межі)")
    OutlinedTextField(from,changeFrom,label={Text("Від РРРР-ММ-ДД")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(to,changeTo,label={Text("До РРРР-ММ-ДД")},modifier=Modifier.fillMaxWidth())
}

@Composable
private fun ForecastScreen(obj:EnergyObject, shared:EnergyViewModel) {
    val model:ForecastViewModel=viewModel(key="forecast-${obj.id}",factory=object:ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T:ViewModel> create(modelClass:Class<T>):T = ForecastViewModel(shared.state,obj.id) as T
    })
    val state by model.state.collectAsStateWithLifecycle()
    val forecast=state.forecast
    Page {
        Text("Прогноз · ${obj.name}",style=MaterialTheme.typography.headlineSmall)
        OutlinedTextField(state.days,model::setDays,label={Text("Горизонт, діб (1–365)")})
        if(state.error!=null) Text(state.error!!,color=MaterialTheme.colorScheme.error)
        else if(forecast==null) Text("Недостатньо історії: потрібно щонайменше два добові записи одного об’єкта.")
        else {
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("${energy(forecast.totalKwh)} кВт·год",style=MaterialTheme.typography.headlineMedium)
                Text("На ${state.days} діб після ${forecast.historyTo}")
                Text("Середнє: ${energy(forecast.meanDailyKwh)} кВт·год/добу")
                Text("Спостережень: ${forecast.count}; ${forecast.historyFrom} — ${forecast.historyTo}")
            } }
        }
        Text("Модель: середнє добове споживання × кількість діб. Припущення: середній режим зберігається. Пропущені дні невідомі, не нульові. Сезонність, погода й зміна обладнання не враховані. Точність на незалежній вибірці не встановлена.")
    }
}

@Composable
private fun AnalyticsScreen(obj:EnergyObject, readings:List<EnergyReading>, all:List<EnergyReading>) {
    var from by rememberSaveable(obj.id) { mutableStateOf("") }
    var to by rememberSaveable(obj.id) { mutableStateOf("") }
    Page {
        Text("Аналітика · ${obj.name}",style=MaterialTheme.typography.headlineSmall)
        DateFilter(from,to,{from=it},{to=it})
        val selected=filter(readings,from,to)
        if(selected==null) Text("Некоректний діапазон дат.",color=MaterialTheme.colorScheme.error)
        else if(selected.isEmpty()) Text("Немає даних для аналізу.")
        else {
            val chronological=selected.sortedBy { it.date }
            Text("Сума: ${energy(selected.sumOf { it.kwh })} кВт·год · спостережень ${selected.size}")
            Text("Середнє: ${energy(selected.map { it.kwh }.average())} кВт·год/добу")
            EnergyChart(dailyChart(chronological).takeLast(60),2,true)
            Text("Графік: останні 60 наявних днів вибраного періоду; пропуски не домислюються.")
            val end=to.takeIf { it.isNotBlank() }?.let(::readingDate) ?: chronological.last().date
            val start=from.takeIf { it.isNotBlank() }?.let(::readingDate) ?: chronological.first().date
            val length=java.time.temporal.ChronoUnit.DAYS.between(start,end)+1
            val previous=ReadingFilter(obj.name,start.minusDays(length),start.minusDays(1)).select(readings)
            Text("Попередній рівний календарний період: ${previous.size} спостережень, ${energy(previous.sumOf { it.kwh })} кВт·год.")
            Text("Порівняння об’єктів за той самий період",style=MaterialTheme.typography.titleMedium)
            val compared=filter(all,from,to).orEmpty().filter { it.date in start..end }.groupBy { it.building }
            compared.forEach { (name,rows) -> Text("$name: ${energy(rows.sumOf { it.kwh })} кВт·год; ${rows.size} днів") }
            Text("Суми періодів з різною повнотою історії не означають зміну ефективності.")
        }
    }
}

