package com.listeze.listeze.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.listeze.listeze.domain.CategorySelectionMode
import com.listeze.listeze.domain.GroceryCategory
import com.listeze.listeze.domain.ListDisplaySection
import com.listeze.listeze.domain.ShoppingItem
import com.listeze.listeze.domain.ShoppingList
import com.listeze.listeze.domain.Store
import com.listeze.listeze.geofence.GeofenceEventBus
import com.listeze.listeze.geofence.StoreGeofencingManager
import kotlinx.coroutines.flow.collectLatest
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListEzeApp(vm: ListEzeViewModel) {
    val nav = rememberNavController()
    val state by vm.state.collectAsState()
    val err by vm.lastErrorMessage.collectAsState()
    val displayMode by vm.preferredListDisplayMode.collectAsState()
    val context = LocalContext.current
    val geofencing = remember { StoreGeofencingManager(context) }

    var pendingEnter by remember { mutableStateOf<List<Store>?>(null) }
    var locationDeniedBanner by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        locationDeniedBanner = !(granted[Manifest.permission.ACCESS_FINE_LOCATION] == true)
        if (!locationDeniedBanner) {
            geofencing.updateGeofences(state.stores)
        }
    }

    LaunchedEffect(Unit) {
        vm.runInitialHydration()
        val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            perms.add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
        permLauncher.launch(perms.toTypedArray())
    }

    LaunchedEffect(state.stores) {
        if (!locationDeniedBanner) {
            geofencing.updateGeofences(state.stores)
        }
    }

    LaunchedEffect(Unit) {
        GeofenceEventBus.pendingStoreChoices.collectLatest { list ->
            pendingEnter = list
        }
    }

    LaunchedEffect(Unit) {
        GeofenceEventBus.exitedStoreId.collectLatest { id ->
            vm.onGeofenceExit(id)
        }
    }

    pendingEnter?.let { choices ->
        if (choices.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { pendingEnter = null },
                title = { Text("Start shopping?") },
                text = {
                    Column {
                        choices.forEach { s ->
                            TextButton(
                                onClick = {
                                    vm.activateShoppingMode(s)
                                    pendingEnter = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.name)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { pendingEnter = null }) { Text("Not now") }
                }
            )
        }
    }

    err?.let { message ->
        AlertDialog(
            onDismissRequest = vm::clearError,
            title = { Text("Error") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = vm::clearError) { Text("OK") } }
        )
    }

    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeRoute(
                vm = vm,
                locationDenied = locationDeniedBanner,
                onOpenList = { id -> nav.navigate("list/$id") },
                onManageStores = { nav.navigate("stores") }
            )
        }
        composable(
            "list/{listId}",
            arguments = listOf(navArgument("listId") { type = NavType.StringType })
        ) { entry ->
            val idStr = entry.arguments?.getString("listId") ?: return@composable
            val listId = runCatching { UUID.fromString(idStr) }.getOrNull() ?: return@composable
            ListDetailRoute(
                vm = vm,
                listId = listId,
                displayMode = displayMode,
                onDisplayModeChange = vm::setPreferredDisplayMode,
                onBack = { nav.popBackStack() }
            )
        }
        composable("stores") {
            StoresRoute(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenAisles = { sid -> nav.navigate("aisles/$sid") }
            )
        }
        composable(
            "aisles/{storeId}",
            arguments = listOf(navArgument("storeId") { type = NavType.StringType })
        ) { entry ->
            val sid = entry.arguments?.getString("storeId")?.let { UUID.fromString(it) } ?: return@composable
            AislesRoute(vm = vm, storeId = sid, onBack = { nav.popBackStack() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeRoute(
    vm: ListEzeViewModel,
    locationDenied: Boolean,
    onOpenList: (UUID) -> Unit,
    onManageStores: () -> Unit
) {
    val state by vm.state.collectAsState()
    val lists = vm.listsForHome
    val active = vm.activeStore
    val shoppingName = vm.shoppingModeStoreName
    val mode by vm.preferredListDisplayMode.collectAsState()

    var showNew by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ListEze") },
                navigationIcon = {
                    IconButton(onClick = onManageStores) {
                        Icon(Icons.Default.Store, contentDescription = "Stores")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showNew = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add list")
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (locationDenied) {
                Text(
                    "Enable location in Settings for store arrival prompts.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (shoppingName != null && mode == ShoppingListDisplayMode.OptimizedRoute) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shopping at $shoppingName (Route)")
                    TextButton(onClick = { vm.deactivateShoppingMode() }) { Text("End") }
                }
            } else if (active != null) {
                Text(
                    "Active store: ${active.name}",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (lists.isEmpty()) {
                Text(
                    "No lists yet. Tap + to create one.",
                    modifier = Modifier.padding(32.dp)
                )
            } else {
                LazyColumn {
                    items(lists, key = { it.id }) { list ->
                        Card(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { onOpenList(list.id) }
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(list.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${list.items.count { !it.isCompleted }} active",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNew) {
        AlertDialog(
            onDismissRequest = { showNew = false },
            title = { Text("New list") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val n = newName.ifBlank { "New List" }
                        vm.createList(n) { id ->
                            showNew = false
                            newName = ""
                            onOpenList(id)
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNew = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListDetailRoute(
    vm: ListEzeViewModel,
    listId: UUID,
    displayMode: ShoppingListDisplayMode,
    onDisplayModeChange: (ShoppingListDisplayMode) -> Unit,
    onBack: () -> Unit
) {
    val list = vm.list(listId)
    var showAdd by remember { mutableStateOf(false) }
    var editItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var storeMenu by remember { mutableStateOf(false) }

    if (list == null) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Text("List") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }) {
            Text("List unavailable", Modifier.padding(it).padding(24.dp))
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(list.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    BoxWithStoreMenu(
                        expanded = storeMenu,
                        onExpanded = { storeMenu = it },
                        stores = vm.storesForDisplay,
                        activeId = vm.state.collectAsState().value.activeStoreId,
                        onSelect = { id -> vm.setActiveStore(id); storeMenu = false },
                        onAddItem = { showAdd = true }
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add item")
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SingleChoiceSegmentedButtonRow(Modifier.padding(16.dp)) {
                SegmentedButton(
                    selected = displayMode == ShoppingListDisplayMode.Standard,
                    onClick = { onDisplayModeChange(ShoppingListDisplayMode.Standard) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("List") }
                SegmentedButton(
                    selected = displayMode == ShoppingListDisplayMode.OptimizedRoute,
                    onClick = { onDisplayModeChange(ShoppingListDisplayMode.OptimizedRoute) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Route") }
            }

            when (displayMode) {
                ShoppingListDisplayMode.Standard -> {
                    val sections = vm.sectionsForList(list)
                    LazyColumn {
                        items(sections, key = { it.id }) { sec ->
                            SectionBlock(
                                section = sec,
                                onToggle = { item -> vm.toggleCompleted(listId, item) },
                                onEdit = { editItem = it },
                                onDelete = { item ->
                                    val idx = sec.items.indexOf(item)
                                    if (idx >= 0) vm.deleteItemsAt(listOf(idx), sec.items, listId)
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
                ShoppingListDisplayMode.OptimizedRoute -> {
                    val route = vm.optimizedRouteFor(list)
                    val total = route.totalItems.coerceAtLeast(1)
                    val done = route.completedItems
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text("${(done * 100) / total}% complete")
                        LinearProgressIndicator(
                            progress = { done.toFloat() / total },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    LazyColumn {
                        items(route.stops, key = { it.id }) { stop ->
                            Text(
                                stop.title,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(16.dp, 8.dp)
                            )
                            stop.items.forEach { item ->
                                ItemRow(
                                    item = item,
                                    onToggle = { vm.toggleCompleted(listId, item) },
                                    onEdit = { editItem = item },
                                    onDelete = {
                                        val i = stop.items.indexOf(item)
                                        vm.deleteItemsAt(listOf(i), stop.items, listId)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddEditItemDialog(
            title = "Add item",
            initial = null,
            list = list,
            vm = vm,
            onDismiss = { showAdd = false },
            onSave = { name, qty, mode, aisle ->
                vm.addItem(listId, name, qty, mode, aisle)
                showAdd = false
            }
        )
    }

    editItem?.let { item ->
        AddEditItemDialog(
            title = "Edit item",
            initial = item,
            list = list,
            vm = vm,
            onDismiss = { editItem = null },
            onSave = { name, qty, mode, aisle ->
                var updated = item.copy(
                    name = name,
                    quantity = qty,
                    category = when (mode) {
                        is CategorySelectionMode.Automatic ->
                            vm.categorization.suggestedCategory(name).rawValue
                        is CategorySelectionMode.Manual -> mode.category.rawValue
                    },
                    categoryManualOverride = mode is CategorySelectionMode.Manual,
                    aisleId = aisle
                )
                if (mode is CategorySelectionMode.Automatic && item.aisleId == null) {
                    val cat = GroceryCategory.resolved(updated.category)
                    updated = updated.copy(
                        aisleId = vm.suggestedAisleId(cat, vm.activeStore)
                    )
                }
                vm.updateItem(listId, updated)
                editItem = null
            }
        )
    }
}

@Composable
private fun BoxWithStoreMenu(
    expanded: Boolean,
    onExpanded: (Boolean) -> Unit,
    stores: List<Store>,
    activeId: UUID?,
    onSelect: (UUID?) -> Unit,
    onAddItem: () -> Unit
) {
    IconButton(onClick = { onExpanded(true) }) {
        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { onExpanded(false) }) {
        DropdownMenuItem(
            text = { Text("Add item") },
            onClick = {
                onAddItem()
                onExpanded(false)
            }
        )
        DropdownMenuItem(
            text = { Text("Category only (no store)") },
            onClick = {
                onSelect(null)
                onExpanded(false)
            }
        )
        stores.forEach { s ->
            DropdownMenuItem(
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = s.id == activeId, onClick = null)
                        Text(s.name)
                    }
                },
                onClick = {
                    onSelect(s.id)
                    onExpanded(false)
                }
            )
        }
    }
}

@Composable
private fun SectionBlock(
    section: ListDisplaySection,
    onToggle: (ShoppingItem) -> Unit,
    onEdit: (ShoppingItem) -> Unit,
    onDelete: (ShoppingItem) -> Unit
) {
    val tint = when (val k = section.kind) {
        is ListDisplaySection.Kind.AisleSection -> MaterialTheme.colorScheme.primary
        is ListDisplaySection.Kind.CategorySection -> k.category.tint
    }
    Text(
        section.title,
        color = tint,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(16.dp, 8.dp)
    )
    section.items.forEach { item ->
        ItemRow(
            item = item,
            onToggle = { onToggle(item) },
            onEdit = { onEdit(item) },
            onDelete = { onDelete(item) }
        )
    }
}

@Composable
private fun ItemRow(
    item: ShoppingItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = item.isCompleted, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f).clickable(onClick = onEdit)) {
            Text(item.name, style = MaterialTheme.typography.bodyLarge)
            val cat = GroceryCategory.resolved(item.category)
            Text(cat.displayName, style = MaterialTheme.typography.bodySmall)
            Text("×${item.quantity}", style = MaterialTheme.typography.labelSmall)
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = "Edit")
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, contentDescription = "Delete")
        }
    }
}

@Composable
private fun AddEditItemDialog(
    title: String,
    initial: ShoppingItem?,
    @Suppress("UNUSED_PARAMETER") list: ShoppingList,
    vm: ListEzeViewModel,
    onDismiss: () -> Unit,
    onSave: (String, Int, CategorySelectionMode, UUID?) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var qty by remember { mutableIntStateOf(initial?.quantity ?: 1) }
    var automatic by remember {
        mutableStateOf(initial?.let { !it.categoryManualOverride } ?: true)
    }
    var manualCat by remember {
        mutableStateOf(
            initial?.let { GroceryCategory.resolved(it.category) } ?: GroceryCategory.Other
        )
    }
    var aisleId by remember { mutableStateOf(initial?.aisleId) }
    val aisles = vm.activeStore?.aislesByOrder.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = qty.toString(),
                    onValueChange = { v -> v.toIntOrNull()?.coerceIn(1, 99)?.let { qty = it } },
                    label = { Text("Quantity") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = automatic, onClick = { automatic = true })
                    Text("Auto category")
                    RadioButton(selected = !automatic, onClick = { automatic = false })
                    Text("Manual")
                }
                if (!automatic) {
                    Text("Category", style = MaterialTheme.typography.labelSmall)
                    LazyColumn(Modifier.height(120.dp)) {
                        items(GroceryCategory.entries.toList()) { c ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { manualCat = c }
                                    .padding(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = manualCat == c, onClick = { manualCat = c })
                                Text(c.displayName)
                            }
                        }
                    }
                }
                if (aisles.isNotEmpty()) {
                    Text("Aisle (optional)", style = MaterialTheme.typography.labelSmall)
                    LazyColumn(Modifier.height(100.dp)) {
                        item {
                            Row(Modifier.clickable { aisleId = null }.padding(4.dp)) {
                                RadioButton(selected = aisleId == null, onClick = { aisleId = null })
                                Text("None")
                            }
                        }
                        items(aisles, key = { it.id }) { a ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { aisleId = a.id }
                                    .padding(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = aisleId == a.id, onClick = { aisleId = a.id })
                                Text(a.name)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mode = if (automatic) CategorySelectionMode.Automatic
                    else CategorySelectionMode.Manual(manualCat)
                    onSave(name.trim(), qty, mode, aisleId)
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoresRoute(
    vm: ListEzeViewModel,
    onBack: () -> Unit,
    onOpenAisles: (UUID) -> Unit
) {
    val stores = vm.storesForDisplay
    val activeId = vm.state.collectAsState().value.activeStoreId
    var showAdd by remember { mutableStateOf(false) }
    var newStore by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stores") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add store")
            }
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding)) {
            items(stores, key = { it.id }) { s ->
                Card(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clickable { onOpenAisles(s.id) }
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                            if (s.id == activeId) Text("Active", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { vm.setActiveStore(s.id) }) { Text("Use") }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New store") },
            text = {
                OutlinedTextField(newStore, { newStore = it }, label = { Text("Name") })
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.createStore(newStore.ifBlank { "Store" })
                        showAdd = false
                        newStore = ""
                    }
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AislesRoute(
    vm: ListEzeViewModel,
    storeId: UUID,
    onBack: () -> Unit
) {
    val store = vm.storesForDisplay.firstOrNull { it.id == storeId }
    var showAdd by remember { mutableStateOf(false) }
    var newAisle by remember { mutableStateOf("") }
    var rename by remember { mutableStateOf<Pair<UUID, String>?>(null) }

    if (store == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Aisles · ${store.name}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add aisle")
            }
        }
    ) { padding ->
        val ordered = store.aislesByOrder
        LazyColumn(Modifier.padding(padding)) {
            items(ordered.size) { idx ->
                val a = ordered[idx]
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(a.name, Modifier.clickable { rename = a.id to a.name })
                    Row {
                        if (idx > 0) {
                            TextButton(onClick = { vm.moveAisle(storeId, idx, idx - 1) }) { Text("↑") }
                        }
                        if (idx < ordered.lastIndex) {
                            TextButton(onClick = { vm.moveAisle(storeId, idx, idx + 1) }) { Text("↓") }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New aisle") },
            text = { OutlinedTextField(newAisle, { newAisle = it }, label = { Text("Name") }) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.createAisle(storeId, newAisle)
                        showAdd = false
                        newAisle = ""
                    }
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    rename?.let { (id, n) ->
        var text by remember { mutableStateOf(n) }
        AlertDialog(
            onDismissRequest = { rename = null },
            title = { Text("Rename aisle") },
            text = { OutlinedTextField(text, { text = it }, label = { Text("Name") }) },
            confirmButton = {
                TextButton(onClick = {
                    vm.renameAisle(storeId, id, text)
                    rename = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { rename = null }) { Text("Cancel") } }
        )
    }
}
