package com.tabremote.hid

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    statusText: String,
    isConnected: Boolean,
    isPro: Boolean,
    airMouseActive: Boolean,
    onPairClick: () -> Unit,
    onRequestDiscoverable: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onSendText: (String, Boolean) -> Unit,
    onKeyPress: (Byte, Byte) -> Unit,
    onMediaCommand: (Int) -> Unit,
    onMouseClick: (Int) -> Unit,
    onMouseMove: (Int, Int) -> Unit,
    onMouseScroll: (Int) -> Unit,
    onAirMouseToggle: (Boolean) -> Unit,
    onWatchRewardedTrial: () -> Unit,
    onBuyLifetimeClick: () -> Unit,
    onBuyYearlyClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    val view = LocalView.current
    var textInput by remember { mutableStateOf("") }
    var autoToggleHangul by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(0) }
    var showProDialog by remember { mutableStateOf(false) }

    fun playHaptic() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("TabRemote Pro", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            if (isPro) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "PRO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF080D1A),
                                    modifier = Modifier
                                        .background(Color(0xFF38BDF8), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isConnected) "● $statusText" else "○ $statusText",
                            fontSize = 11.sp,
                            color = if (isConnected) Color(0xFF38BDF8) else Color(0xFF94A3B8)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { playHaptic(); onRequestBatteryOptimization() }) {
                        Icon(
                            Icons.Default.BatterySaver,
                            contentDescription = "절전 모드 제외",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Button(
                        onClick = { playHaptic(); onPairClick() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Bluetooth, contentDescription = "Connect", tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("기기 연결", fontSize = 12.sp, color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF11192E))
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF11192E))
                        .padding(vertical = 4.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TextButton(onClick = { playHaptic(); onMediaCommand(HidDescriptor.MEDIA_BACK) }) {
                        Text("뒤로", color = Color(0xFFCBD5E1))
                    }
                    TextButton(onClick = { playHaptic(); onMediaCommand(HidDescriptor.MEDIA_HOME) }) {
                        Text("홈", color = Color(0xFFCBD5E1))
                    }
                    TextButton(onClick = { playHaptic(); onMediaCommand(HidDescriptor.MEDIA_VOL_DOWN) }) {
                        Text("음량 -", color = Color(0xFFCBD5E1))
                    }
                    TextButton(onClick = { playHaptic(); onMediaCommand(HidDescriptor.MEDIA_VOL_UP) }) {
                        Text("음량 +", color = Color(0xFFCBD5E1))
                    }
                }

                if (!isPro) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E1B4B))))
                            .clickable { playHaptic(); showProDialog = true }
                            .padding(vertical = 8.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "👑 광고 제거 & 에어마우스 무제한 PRO 잠금 해제",
                            color = Color(0xFFFBBF24),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF080D1A)),
                        factory = { ctx ->
                            AdView(ctx).apply {
                                setAdSize(AdSize.BANNER)
                                adUnitId = ctx.getString(R.string.admob_banner_id)
                                loadAd(AdRequest.Builder().build())
                            }
                        }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF080D1A))
                .padding(14.dp)
        ) {
            // 미연결 시 단계별 페어링 온보딩 카드
            if (!isConnected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .background(Color(0xFF11192E), RoundedCornerShape(12.dp))
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("처음 연결하시나요?", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "1) [검색 허용] 누르기 → 2) 태블릿 블루투스 설정에서 내 폰 선택",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { playHaptic(); onRequestDiscoverable() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("검색 허용", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF080D1A))
                    }
                }
            }

            // 원격 한/영 텍스트 전송 바
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF11192E), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { playHaptic(); onKeyPress(HidDescriptor.KEY_SPACE, HidDescriptor.MOD_LEFT_SHIFT) }) {
                        Icon(Icons.Default.Language, contentDescription = "한/영 전환", tint = Color(0xFF38BDF8))
                    }
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("태블릿 검색창에 입력할 글자...", fontSize = 12.sp, color = Color(0xFF64748B)) },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF1E293B),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true
                    )
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = {
                            playHaptic()
                            onSendText(textInput, autoToggleHangul)
                            textInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("전송", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF080D1A))
                    }
                }
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "한글이 영문(dkssud)으로 찍히면 좌측 🌐 한/영 버튼을 먼저 누르세요.",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3단 모드 선택 탭
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF11192E), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("트랙패드·에어", "OTT·미디어", "전자책 넘김").forEachIndexed { index, title ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                if (selectedMode == index) Color(0xFF38BDF8) else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { playHaptic(); selectedMode = index }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            title,
                            color = if (selectedMode == index) Color(0xFF080D1A) else Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 중앙 제어 영역
            Box(modifier = Modifier.weight(1f)) {
                when (selectedMode) {
                    0 -> TrackpadPanel(
                        isPro = isPro,
                        airMouseActive = airMouseActive,
                        onAirMouseToggle = onAirMouseToggle,
                        onMouseMove = onMouseMove,
                        onMouseClick = onMouseClick,
                        onMouseScroll = onMouseScroll,
                        onOpenProModal = { showProDialog = true }
                    )
                    1 -> MediaPanel(onKeyPress, onMediaCommand)
                    2 -> EbookPanel(onKeyPress)
                }
            }
        }
    }

    if (showProDialog) {
        AlertDialog(
            onDismissRequest = { showProDialog = false },
            containerColor = Color(0xFF11192E),
            title = { Text("👑 TabRemote Pro 업그레이드", fontWeight = FontWeight.Bold, color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• 모든 배너 및 전면 광고 영구 제거", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Text("• 자이로스코프 에어마우스 무제한 사용", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Text("• 백그라운드 자동 재연결 우선 지원", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { playHaptic(); onBuyLifetimeClick(); showProDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
                    ) {
                        Text("평생 소장 구매 (₩5,900)", color = Color(0xFF080D1A), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { playHaptic(); onBuyYearlyClick(); showProDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("연간 구독 (₩2,900 / 년)", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = { playHaptic(); onWatchRewardedTrial(); showProDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🎬 짧은 광고 보고 24시간 Pro 무료 체험", color = Color(0xFFFBBF24), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { playHaptic(); onRestoreClick(); showProDialog = false }) {
                    Text("구매 복원", color = Color(0xFF94A3B8))
                }
            },
            dismissButton = {
                TextButton(onClick = { showProDialog = false }) {
                    Text("닫기", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}

@Composable
fun TrackpadPanel(
    isPro: Boolean,
    airMouseActive: Boolean,
    onAirMouseToggle: (Boolean) -> Unit,
    onMouseMove: (Int, Int) -> Unit,
    onMouseClick: (Int) -> Unit,
    onMouseScroll: (Int) -> Unit,
    onOpenProModal: () -> Unit
) {
    val view = LocalView.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        ) {
            Text(
                text = if (isPro) "자이로 에어마우스 (허공 조작)" else "자이로 에어마우스 [PRO]",
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = airMouseActive,
                onCheckedChange = {
                    if (!isPro) {
                        onOpenProModal()
                    } else {
                        onAirMouseToggle(it)
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF11192E), RoundedCornerShape(20.dp))
                .border(
                    width = if (airMouseActive) 2.dp else 1.dp,
                    color = if (airMouseActive) Color(0xFF38BDF8) else Color(0xFF1E293B),
                    shape = RoundedCornerShape(20.dp)
                )
                .pointerInput(airMouseActive) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (!airMouseActive) {
                                onMouseMove(
                                    (dragAmount.x * 1.4f).roundToInt(),
                                    (dragAmount.y * 1.4f).roundToInt()
                                )
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onMouseClick(1)
                        },
                        onLongPress = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onMouseClick(2)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    if (airMouseActive) Icons.Default.Gesture else Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (airMouseActive) "에어마우스 작동 중" else "트랙패드 영역",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (airMouseActive) "폰을 허공에서 움직여 포인터 이동 · 화면 터치 시 클릭"
                    else "드래그: 커서 이동 · 탭: 좌클릭 · 길게 터치: 우클릭",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Button(
                onClick = { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onMouseClick(1) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
            ) {
                Text("좌클릭", color = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onMouseScroll(-2) },
                modifier = Modifier
                    .width(72.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF11192E))
            ) {
                Text("스크롤▼", fontSize = 11.sp, color = Color(0xFF38BDF8))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onMouseClick(2) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
            ) {
                Text("우클릭", color = Color.White)
            }
        }
    }
}

@Composable
fun MediaPanel(onKeyPress: (Byte, Byte) -> Unit, onMediaCommand: (Int) -> Unit) {
    val view = LocalView.current
    fun playHaptic() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(
            onClick = { playHaptic(); onKeyPress(HidDescriptor.KEY_UP, 0) },
            modifier = Modifier
                .size(66.dp)
                .background(Color(0xFF1E293B), RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
        ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Up", tint = Color.White) }

        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { playHaptic(); onKeyPress(HidDescriptor.KEY_LEFT, 0) },
                modifier = Modifier
                    .size(66.dp)
                    .background(Color(0xFF1E293B), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
            ) { Icon(Icons.Default.ArrowBack, contentDescription = "Left", tint = Color.White) }

            Spacer(Modifier.width(12.dp))

            Button(
                onClick = { playHaptic(); onKeyPress(HidDescriptor.KEY_ENTER, 0) },
                modifier = Modifier.size(80.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
            ) { Text("확인", fontWeight = FontWeight.Bold, color = Color(0xFF080D1A), fontSize = 16.sp) }

            Spacer(Modifier.width(12.dp))

            IconButton(
                onClick = { playHaptic(); onKeyPress(HidDescriptor.KEY_RIGHT, 0) },
                modifier = Modifier
                    .size(66.dp)
                    .background(Color(0xFF1E293B), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
            ) { Icon(Icons.Default.ArrowForward, contentDescription = "Right", tint = Color.White) }
        }

        IconButton(
            onClick = { playHaptic(); onKeyPress(HidDescriptor.KEY_DOWN, 0) },
            modifier = Modifier
                .size(66.dp)
                .background(Color(0xFF1E293B), RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
        ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Down", tint = Color.White) }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Button(
                onClick = { playHaptic(); onMediaCommand(HidDescriptor.MEDIA_PREV_TRACK) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF11192E))
            ) { Text("이전", color = Color.White) }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { playHaptic(); onMediaCommand(HidDescriptor.MEDIA_PLAY_PAUSE) },
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
            ) { Text("재생 / 일시정지", color = Color(0xFF080D1A), fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { playHaptic(); onMediaCommand(HidDescriptor.MEDIA_NEXT_TRACK) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF11192E))
            ) { Text("다음", color = Color.White) }
        }
    }
}

@Composable
fun EbookPanel(onKeyPress: (Byte, Byte) -> Unit) {
    val view = LocalView.current
    Column(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onKeyPress(HidDescriptor.KEY_LEFT, 0)
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ArrowBackIos, contentDescription = null, tint = Color(0xFF38BDF8))
                Spacer(Modifier.width(10.dp))
                Text("이전 페이지", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onKeyPress(HidDescriptor.KEY_RIGHT, 0)
            },
            modifier = Modifier
                .weight(1.5f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("다음 페이지", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF080D1A))
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.ArrowForwardIos, contentDescription = null, tint = Color(0xFF080D1A))
            }
        }
    }
}
