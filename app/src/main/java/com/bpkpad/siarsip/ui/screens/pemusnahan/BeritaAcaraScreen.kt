package com.bpkpad.siarsip.ui.screens.pemusnahan

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bpkpad.siarsip.core.utils.ResultState
import com.bpkpad.siarsip.feature.arsip.domain.model.BeritaAcaraItem
import com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan
import com.bpkpad.siarsip.feature.arsip.presentation.BeritaAcaraViewModel
import com.bpkpad.siarsip.ui.components.DrawerRoutes
import com.bpkpad.siarsip.ui.components.PemusnahanDrawerContent
import com.bpkpad.siarsip.ui.components.PemusnahanBottomBar
import com.bpkpad.siarsip.ui.theme.*
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip

// ─────────────────────────────────────────────────────────────
//  Data Class Input Penandatangan
// ─────────────────────────────────────────────────────────────
data class PenandatanganInputState(
    val id: String = "",
    val nama: String = "",
    val jabatan: String = "",
    val role: String = "SAKSI_LAINNYA"
)

// ─────────────────────────────────────────────────────────────
//  Screen Utama
// ─────────────────────────────────────────────────────────────
@Composable
fun BeritaAcaraScreen(
    onNavigate: (String) -> Unit = {},
    onCardClick: (BeritaAcaraItem) -> Unit = {},
    viewModel: BeritaAcaraViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var searchQuery  by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("Semua") }

    // Form states
    var showCreateDialog by remember { mutableStateOf(false) }
    var nomorBa by remember { mutableStateOf("") }
    var tanggalEksekusi by remember { mutableStateOf("") }
    var keterangan by remember { mutableStateOf("") }
    var metode by remember { mutableStateOf("Pencacahan") }
    var selectedProposalId by remember { mutableStateOf("") }
    val signatoriesList = remember { mutableStateListOf<PenandatanganInputState>() }

    val approvedProposals by viewModel.approvedProposals.collectAsState()
    val createState by viewModel.createState.collectAsState()
    val selectedFotoUris by viewModel.selectedFotoUris.collectAsState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3),
        onResult = { uris ->
            viewModel.addFotoUris(uris.map { it.toString() })
        }
    )

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope       = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsState()
    val beritaAcaraList = (uiState as? ResultState.Success)?.data ?: emptyList()
    val filters = remember(beritaAcaraList) {
        val uniqueYears = beritaAcaraList.map { it.tahun }.distinct().sortedDescending()
        listOf("Semua") + uniqueYears
    }

    ModalNavigationDrawer(
        drawerState   = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier             = Modifier.fillMaxWidth(0.86f),
                drawerContainerColor = CardWhite,
                drawerShape          = RoundedCornerShape(0.dp)
            ) {
                PemusnahanDrawerContent(
                    currentRoute = DrawerRoutes.BERITA_ACARA,
                    onNavigate   = { route ->
                        scope.launch { drawerState.close() }
                        onNavigate(route)
                    },
                    onLogout = {
                        scope.launch { drawerState.close() }
                        onNavigate("logout")
                    }
                )
            }
        }
    ) {
        Scaffold(
            containerColor = BgDashboard,
            bottomBar = {
                PemusnahanBottomBar(
                    currentRoute = DrawerRoutes.BERITA_ACARA,
                    onNavigate   = onNavigate
                )
            },
            topBar = {
                BATopBar(onMenuClick = { scope.launch { drawerState.open() } })
            },
            floatingActionButton = {
                if (!viewModel.isKasubbag) {
                    FloatingActionButton(
                        onClick = {
                            signatoriesList.clear()
                            signatoriesList.add(PenandatanganInputState(role = "PENANGGUNG_JAWAB", jabatan = "a.n Kepala Badan Pengelolaan Keuangan, Pendapatan dan Aset Daerah Kab. Balangan, Sekretaris"))
                            signatoriesList.add(PenandatanganInputState(role = "SAKSI_1", jabatan = "Inspektorat Kabupaten Balangan"))
                            signatoriesList.add(PenandatanganInputState(role = "SAKSI_2", jabatan = "Bagian Hukum Setda Balangan"))
                            nomorBa = ""
                            tanggalEksekusi = ""
                            keterangan = ""
                            metode = "Pencacahan"
                            selectedProposalId = ""
                            viewModel.clearFotoUris()
                            viewModel.resetCreateState()
                            showCreateDialog = true
                        },
                        containerColor = GreenPrimary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.Add, "Buat Berita Acara")
                    }
                }
            }
        ) { padding ->
            when (val state = uiState) {
                is ResultState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GreenPrimary)
                    }
                }
                is ResultState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Gagal memuat data: ${state.exception.message}",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 14.sp
                        )
                    }
                }
                is ResultState.Success -> {
                    val beritaAcaraList = state.data
                    val filteredList = beritaAcaraList.filter { ba ->
                        val matchFilter = activeFilter == "Semua" || ba.tahun == activeFilter
                        val matchSearch = searchQuery.isBlank() ||
                                ba.nomor.contains(searchQuery, ignoreCase = true) ||
                                ba.berkasNomor.contains(searchQuery, ignoreCase = true) ||
                                ba.perihal.contains(searchQuery, ignoreCase = true)
                        matchFilter && matchSearch
                    }

                    val currentYear = com.bpkpad.siarsip.core.utils.JraRules.getCurrentYear().toString()
                    val countTahunIni = beritaAcaraList.count { it.tahun == currentYear }
                    val totalArsip    = beritaAcaraList.sumOf { it.jumlahArsip }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BAStatBox("${beritaAcaraList.size}", "Total BA",
                                    Icons.Filled.Description, CardWhite, TextHead, Modifier.weight(1f))
                                BAStatBox("$countTahunIni", "Tahun Ini",
                                    Icons.Filled.CalendarMonth, GreenLight, GreenPrimary, Modifier.weight(1f))
                                BAStatBox("$totalArsip", "Arsip Musnah",
                                    Icons.Filled.LocalFireDepartment, AmberBg, AmberText, Modifier.weight(1f))
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text("Cari nomor BA, berkas, atau perihal...",
                                        fontSize = 13.sp, color = TextHint)
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search, null,
                                        tint = TextHint, modifier = Modifier.size(20.dp))
                                },
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Filled.Close, null,
                                                tint = TextHint, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = baFieldColors(),
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            )
                        }

                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                items(filters) { filter ->
                                    BAFilterChip(
                                        label = filter,
                                        isActive = activeFilter == filter,
                                        onClick = { activeFilter = filter }
                                    )
                                }
                            }
                        }

                        item {
                            Text("Menampilkan ${filteredList.size} berita acara",
                                fontSize = 11.sp, color = TextHint)
                        }

                        items(filteredList, key = { it.id }) { ba ->
                            BeritaAcaraCard(
                                ba = ba,
                                onClick = { onCardClick(ba) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val textFieldColors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextHead,
            unfocusedTextColor = TextBody,
            focusedBorderColor = GreenPrimary,
            unfocusedBorderColor = BorderGray,
            focusedLabelColor = GreenPrimary,
            unfocusedLabelColor = TextHint,
            cursorColor = GreenPrimary
        )

        AlertDialog(
            onDismissRequest = { if (createState !is ResultState.Loading) showCreateDialog = false },
            title = { Text("Buat Berita Acara Pemusnahan", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextHead) },
            containerColor = CardWhite,
            shape = RoundedCornerShape(16.dp),
            text = {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Dropdown untuk berkas usulan APPROVED
                    Text("Pilih Berkas Usul Musnah:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextHead)
                    
                    var proposalDropdownExpanded by remember { mutableStateOf(false) }
                    val selectedProposal = approvedProposals.find { it.id == selectedProposalId }
                    Box(modifier = Modifier.fillMaxWidth().clickable { proposalDropdownExpanded = true }) {
                        OutlinedTextField(
                            value = selectedProposal?.nomorBerkas ?: "Pilih Berkas Usul Musnah",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Berkas Usulan APPROVED") },
                            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledBorderColor = BorderGray,
                                disabledTextColor = if (selectedProposalId.isNotBlank()) TextHead else TextHint,
                                disabledLabelColor = TextHint,
                                disabledPlaceholderColor = TextHint
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        DropdownMenu(
                            expanded = proposalDropdownExpanded,
                            onDismissRequest = { proposalDropdownExpanded = false },
                            modifier = Modifier.background(CardWhite),
                            containerColor = CardWhite
                        ) {
                            approvedProposals.forEach { prop ->
                                DropdownMenuItem(
                                    text = { Text("${prop.nomorBerkas} - ${prop.perihal}", color = TextHead) },
                                    onClick = {
                                        selectedProposalId = prop.id
                                        proposalDropdownExpanded = false
                                    }
                                )
                            }
                            if (approvedProposals.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Tidak ada berkas APPROVED tersedia", color = TextHint) },
                                    onClick = { proposalDropdownExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Form Berita Acara
                    Text("Metadata Berita Acara:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextHead)
                    
                    OutlinedTextField(
                        value = nomorBa,
                        onValueChange = { nomorBa = it },
                        label = { Text("Nomor Berita Acara") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors
                    )

                    val selectedProposalMinDate = remember(selectedProposal?.tanggal) {
                        com.bpkpad.siarsip.core.utils.PemusnahanInputRules.parseFlexibleDate(selectedProposal?.tanggal)
                    }
                    LaunchedEffect(selectedProposalMinDate) {
                        val currentExecDate = com.bpkpad.siarsip.core.utils.PemusnahanInputRules.parseFlexibleDate(tanggalEksekusi)
                        if (selectedProposalMinDate != null && currentExecDate != null && currentExecDate.isBefore(selectedProposalMinDate)) {
                            tanggalEksekusi = ""
                        }
                    }

                    com.bpkpad.siarsip.ui.components.PemusnahanDatePickerField(
                        value = tanggalEksekusi,
                        onDateSelected = { tanggalEksekusi = it },
                        floatingLabel = "Tanggal Eksekusi",
                        placeholder = "Pilih tanggal eksekusi",
                        datePattern = "d MMMM yyyy",
                        locale = java.util.Locale.forLanguageTag("id-ID"),
                        minDate = selectedProposalMinDate,
                        maxDate = java.time.LocalDate.now(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = keterangan,
                        onValueChange = { keterangan = it },
                        label = { Text("Keterangan Tambahan") },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = textFieldColors
                    )

                    Spacer(Modifier.height(4.dp))

                    Text("Metode Pemusnahan:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextHead)
                    var metodeDropdownExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth().clickable { metodeDropdownExpanded = true }) {
                        OutlinedTextField(
                            value = metode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Metode Pemusnahan") },
                            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledBorderColor = BorderGray,
                                disabledTextColor = TextHead,
                                disabledLabelColor = TextHint
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        DropdownMenu(
                            expanded = metodeDropdownExpanded,
                            onDismissRequest = { metodeDropdownExpanded = false },
                            modifier = Modifier.background(CardWhite),
                            containerColor = CardWhite
                        ) {
                            val metodeOptions = listOf("Pencacahan", "Pembakaran", "Peleburan", "Pemusnahan Kimiawi")
                            metodeOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt, color = TextHead) },
                                    onClick = {
                                        metode = opt
                                        metodeDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Dynamic Signatories
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daftar Penandatangan & Saksi:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextHead)
                        TextButton(
                            onClick = {
                                val currentSaksiCount = signatoriesList.count { it.role != "PENANGGUNG_JAWAB" }
                                val nextIdx = currentSaksiCount + 1
                                val defaultJabatan = if (nextIdx == 3) {
                                    "Kepala Sub Bagian Umum dan Kepegawaian Badan Pengelolaan Keuangan, Pendapatan dan Aset Daerah Kabupaten Balangan"
                                } else ""
                                signatoriesList.add(
                                    PenandatanganInputState(
                                        role = "SAKSI_$nextIdx",
                                        jabatan = defaultJabatan
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tambah Saksi", fontSize = 11.sp)
                        }
                    }

                    signatoriesList.forEachIndexed { index, sig ->
                        val isPj = sig.role == "PENANGGUNG_JAWAB"
                        val saksiCount = signatoriesList.count { it.role != "PENANGGUNG_JAWAB" }
                        val saksiNumber = if (isPj) 0 else signatoriesList.take(index).count { it.role != "PENANGGUNG_JAWAB" } + 1

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = BgDashboard),
                            border = BorderStroke(0.5.dp, BorderGray)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val headerTitle = if (isPj) "Penandatangan BPKPAD (Kanan Dokumen)" else "Saksi #$saksiNumber (Kiri Dokumen)"
                                    Text(headerTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GreenPrimary)
                                    if (!isPj && saksiCount > 2) {
                                        IconButton(
                                            onClick = { signatoriesList.removeAt(index) },
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, null, tint = DangerText, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = sig.nama,
                                    onValueChange = { newNama ->
                                        signatoriesList[index] = sig.copy(nama = newNama)
                                    },
                                    label = { Text(if (isPj) "Nama Lengkap Pejabat" else "Nama Lengkap Saksi") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = textFieldColors
                                )

                                OutlinedTextField(
                                    value = sig.jabatan,
                                    onValueChange = { newJab ->
                                        signatoriesList[index] = sig.copy(jabatan = newJab)
                                    },
                                    label = { Text(if (isPj) "Jabatan Pejabat (Kanan)" else "Jabatan / Instansi Saksi (Kiri)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = textFieldColors
                                )
                            }
                        }
                    }

                    // ── Section Upload Foto Dokumentasi (OUTSIDE signatories loop) ──────
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "FOTO DOKUMENTASI PEMUSNAHAN (MAKSIMAL 3 FOTO)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextHint,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (selectedFotoUris.size < 3) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GreenPrimary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = GreenPrimary
                            )
                        ) {
                            Icon(
                                Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Upload Foto",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (selectedFotoUris.isNotEmpty()) "Tambah Foto (${selectedFotoUris.size}/3)" else "Upload Foto Dokumentasi (Maks 3)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (selectedFotoUris.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectedFotoUris.forEachIndexed { imgIndex, uriStr ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(110.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, BorderGray, RoundedCornerShape(10.dp))
                                ) {
                                    AsyncImage(
                                        model = uriStr,
                                        contentDescription = "Foto ${imgIndex + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    IconButton(
                                        onClick = { viewModel.removeFotoUri(imgIndex) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(9999.dp))
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Hapus Foto",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            // Fill remaining space if less than 3
                            repeat(3 - selectedFotoUris.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val pj = signatoriesList.firstOrNull { it.role == "PENANGGUNG_JAWAB" }
                val saksiItems = signatoriesList.filter { it.role != "PENANGGUNG_JAWAB" }
                val isPjValid = pj == null || (pj.nama.isBlank() && pj.jabatan.isBlank()) || (pj.nama.isNotBlank() && pj.jabatan.isNotBlank())
                val isSaksiValid = saksiItems.size >= 2 && saksiItems.all { it.nama.isNotBlank() && it.jabatan.isNotBlank() }

                val isSubmitEnabled = nomorBa.isNotBlank() &&
                        tanggalEksekusi.isNotBlank() &&
                        selectedProposalId.isNotBlank() &&
                        isPjValid &&
                        isSaksiValid

                Button(
                    onClick = {
                        val nomorBaErr = com.bpkpad.siarsip.core.utils.PemusnahanInputRules.validateNomorBa(nomorBa)
                        if (nomorBaErr != null) {
                            Toast.makeText(context, nomorBaErr, Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val mappedSigs = signatoriesList
                            .filter { it.nama.isNotBlank() }
                            .mapIndexed { idx, it ->
                                Penandatangan(
                                    id = "",
                                    beritaAcaraId = "",
                                    nama = com.bpkpad.siarsip.core.utils.PemusnahanInputRules.sanitize(it.nama),
                                    jabatan = com.bpkpad.siarsip.core.utils.PemusnahanInputRules.sanitize(it.jabatan),
                                    role = it.role,
                                    urutan = idx + 1
                                )
                            }
                        viewModel.createBeritaAcara(
                            nomorBa = com.bpkpad.siarsip.core.utils.PemusnahanInputRules.sanitize(nomorBa),
                            tanggalEksekusi = tanggalEksekusi,
                            keterangan = com.bpkpad.siarsip.core.utils.PemusnahanInputRules.sanitize(keterangan).takeIf { it.isNotBlank() },
                            metode = metode,
                            proposalId = selectedProposalId,
                            signatories = mappedSigs
                        )
                    },
                    enabled = isSubmitEnabled && createState !is ResultState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GreenPrimary,
                        contentColor = Color.White,
                        disabledContainerColor = GreenPrimary.copy(alpha = 0.4f),
                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                    )
                ) {
                    if (createState is ResultState.Loading) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simpan BA", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateDialog = false },
                    enabled = createState !is ResultState.Loading
                ) {
                    Text("Batal", color = DangerText, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    LaunchedEffect(createState) {
        if (createState is ResultState.Success && showCreateDialog) {
            showCreateDialog = false
            Toast.makeText(context, "Berita Acara berhasil dibuat!", Toast.LENGTH_SHORT).show()
        } else if (createState is ResultState.Error) {
            Toast.makeText(context, "Gagal: ${(createState as ResultState.Error).exception.message}", Toast.LENGTH_LONG).show()
            viewModel.resetCreateState()
        }
    }
}


// ─────────────────────────────────────────────────────────────
//  Top Bar
// ─────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BATopBar(onMenuClick: () -> Unit) {
    TopAppBar(
        title = {
            Column {
                Text("Berita Acara",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Pencatatan setelah pemusnahan",
                    fontSize = 10.sp, color = Color.White.copy(alpha = 0.6f))
            }
        },
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(Icons.Filled.Menu, "Buka menu", tint = Color.White)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenPrimary)
    )
}

// ─────────────────────────────────────────────────────────────
//  Stat Box
// ─────────────────────────────────────────────────────────────
@Composable
private fun BAStatBox(
    value: String,
    label: String,
    icon: ImageVector,
    bgColor: Color,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(12.dp))
            .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(5.dp))
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.SemiBold,
            color = TextHint, letterSpacing = 0.3.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

// ─────────────────────────────────────────────────────────────
//  Filter Chip
// ─────────────────────────────────────────────────────────────
@Composable
private fun BAFilterChip(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(
                if (isActive) GreenPrimary else CardWhite,
                RoundedCornerShape(9999.dp)
            )
            .border(
                1.5.dp,
                if (isActive) GreenPrimary else BorderGray,
                RoundedCornerShape(9999.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 15.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            color = if (isActive) Color.White else TextBody)
    }
}

// ─────────────────────────────────────────────────────────────
//  Berita Acara Card — clickable (no accordion)
// ─────────────────────────────────────────────────────────────
@Composable
private fun BeritaAcaraCard(
    ba: BeritaAcaraItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderGray)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DateBox(dateMultiline = ba.tanggalShort)

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = ba.nomor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextHead,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier
                                .background(GreenLight, RoundedCornerShape(9999.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = GreenPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "Tervalidasi",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GreenPrimary
                            )
                        }
                    }

                    Spacer(Modifier.height(5.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            tint = TextHint,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = ba.berkasNomor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (ba.berkasNomor != "-") GreenPrimary else TextHint
                        )
                        Text("•", fontSize = 11.sp, color = TextHint)
                        Text(
                            text = "${ba.jumlahArsip} arsip",
                            fontSize = 11.sp,
                            color = TextBody
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = ba.perihal,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextHead,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = BorderGray)

            // Footer: clickable hint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Article,
                        contentDescription = null,
                        tint = GreenPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Lihat detail lengkap",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GreenPrimary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = GreenPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  Date Box / Thumbnail BA
// ─────────────────────────────────────────────────────────────
@Composable
private fun DateBox(dateMultiline: String) {
    val parts = dateMultiline.split("\n")
    val day = parts.getOrNull(0)?.trim() ?: ""
    val rawMonth = parts.getOrNull(1)?.trim() ?: ""
    val month = rawMonth.lowercase().replaceFirstChar { it.uppercase() }
    val year = parts.getOrNull(2)?.trim() ?: ""
    val monthYear = if (year.isNotBlank()) "$month $year" else month

    Column(
        modifier = Modifier
            .size(width = 66.dp, height = 66.dp)
            .background(GreenPrimary, RoundedCornerShape(14.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = day,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            lineHeight = 24.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = monthYear,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1
        )
    }
}

@Composable
private fun baFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GreenPrimary,
    unfocusedBorderColor = BorderGray,
    focusedContainerColor = CardWhite,
    unfocusedContainerColor = CardWhite,
    focusedTextColor = TextHead,
    unfocusedTextColor = TextHead,
    cursorColor = GreenPrimary
)

@Preview(showBackground = true, widthDp = 375, heightDp = 812)
@Composable
fun BeritaAcaraPreview() {
    BeritaAcaraScreen()
}