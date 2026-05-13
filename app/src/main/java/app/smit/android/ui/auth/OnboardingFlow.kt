package app.smit.android.ui.auth

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.smit.android.ui.theme.SmitCharcoal
import app.smit.android.ui.theme.SmitCharcoalSoft
import app.smit.android.ui.theme.SmitCream
import app.smit.android.ui.theme.SmitGray
import app.smit.android.ui.theme.SmitMint
import coil.compose.AsyncImage

private val STYLE_TAG_OPTIONS = listOf(
    "미니멀", "캐주얼", "데이트룩", "스포티", "빈티지", "스트릿", "포멀", "내추럴",
)

private val CITY_OPTIONS = listOf(
    "서울", "경기", "인천", "부산", "대구", "대전", "광주", "울산", "세종",
    "강원", "충북", "충남", "전북", "전남", "경북", "경남", "제주",
)

/**
 * 온보딩 5단계 흐름:
 * 1 NICKNAME → 2 AGE_GENDER → 3 CITY → 4 STYLE_TAGS → 5 PHOTO_BIO
 */
@Composable
fun OnboardingFlow(
    onCompleted: () -> Unit,
    vm: OnboardingViewModel = hiltViewModel(),
) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val photoState by vm.photo.collectAsStateWithLifecycle()
    var step by remember { mutableIntStateOf(1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SmitCharcoal)
            .padding(horizontal = 24.dp, vertical = 48.dp),
    ) {
        when (step) {
            1 -> StepNickname(
                nickname = draft.nickname,
                onNickname = vm::setNickname,
                onNext = { step = 2 },
            )
            2 -> StepAgeGender(
                age = draft.age,
                gender = draft.gender,
                onAge = vm::setAge,
                onGender = vm::setGender,
                onNext = { step = 3 },
            )
            3 -> StepCity(
                city = draft.city,
                onCity = vm::setCity,
                onNext = { step = 4 },
            )
            4 -> StepStyleTags(
                selected = draft.styleTags,
                onTags = vm::setStyleTags,
                onNext = { step = 5 },
            )
            5 -> StepPhotoBio(
                bio = draft.bio,
                photoState = photoState,
                onBio = vm::setBio,
                onPhoto = vm::uploadPhoto,
                onComplete = {
                    vm.acceptTerms()
                    vm.complete(onCompleted)
                },
            )
        }
    }
}

@Composable
private fun StepNickname(nickname: String, onNickname: (String) -> Unit, onNext: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        StepTitle("닉네임을 정해주세요")
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = nickname,
            onValueChange = onNickname,
            label = { Text("닉네임 (최대 10자)", color = SmitGray) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = smitTextFieldColors(),
        )
        Spacer(Modifier.height(32.dp))
        SmitNextButton(
            label = "다음",
            enabled = nickname.trim().isNotBlank(),
            onClick = onNext,
        )
    }
}

@Composable
private fun StepAgeGender(
    age: Int, gender: String,
    onAge: (Int) -> Unit, onGender: (String) -> Unit,
    onNext: () -> Unit,
) {
    var ageText by remember { mutableStateOf(if (age > 0) age.toString() else "") }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        StepTitle("나이와 성별을 알려주세요")
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = ageText,
            onValueChange = { v ->
                ageText = v.filter { it.isDigit() }.take(2)
                ageText.toIntOrNull()?.let { onAge(it) }
            },
            label = { Text("나이", color = SmitGray) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = smitTextFieldColors(),
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("male" to "남성", "female" to "여성").forEach { (v, label) ->
                FilterChip(
                    selected = gender == v,
                    onClick = { onGender(v) },
                    label = { Text(label) },
                    colors = smitChipColors(),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        SmitNextButton(
            label = "다음",
            enabled = (ageText.toIntOrNull() ?: 0) >= 19 && gender.isNotBlank(),
            onClick = onNext,
        )
        if ((ageText.toIntOrNull() ?: 0) in 1..18) {
            Spacer(Modifier.height(8.dp))
            Text("만 19세 이상만 가입할 수 있어요", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun StepCity(city: String, onCity: (String) -> Unit, onNext: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        StepTitle("활동 지역을 선택해주세요")
        Spacer(Modifier.height(24.dp))
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CITY_OPTIONS.forEach { c ->
                FilterChip(
                    selected = city == c,
                    onClick = { onCity(c) },
                    label = { Text(c) },
                    colors = smitChipColors(),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        SmitNextButton("다음", enabled = city.isNotBlank(), onClick = onNext)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepStyleTags(
    selected: List<String>,
    onTags: (List<String>) -> Unit,
    onNext: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        StepTitle("스타일 태그를 골라주세요 (최대 3개)")
        Spacer(Modifier.height(24.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            STYLE_TAG_OPTIONS.forEach { tag ->
                FilterChip(
                    selected = selected.contains(tag),
                    onClick = {
                        onTags(if (selected.contains(tag)) selected - tag else (selected + tag).take(3))
                    },
                    label = { Text(tag) },
                    colors = smitChipColors(),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        SmitNextButton("다음", enabled = selected.isNotEmpty(), onClick = onNext)
    }
}

@Composable
private fun StepPhotoBio(
    bio: String,
    photoState: OnboardingViewModel.PhotoState,
    onBio: (String) -> Unit,
    onPhoto: (Uri) -> Unit,
    onComplete: () -> Unit,
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { onPhoto(it) }
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        StepTitle("사진과 한 줄 소개")
        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SmitCharcoalSoft)
                .then(Modifier.align(Alignment.CenterHorizontally)),
            contentAlignment = Alignment.Center,
        ) {
            when (photoState) {
                is OnboardingViewModel.PhotoState.Uploading -> CircularProgressIndicator(color = SmitMint, modifier = Modifier.size(32.dp))
                is OnboardingViewModel.PhotoState.Done -> AsyncImage(
                    model = photoState.url,
                    contentDescription = "프로필 사진",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> Button(
                    onClick = { launcher.launch("image/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = SmitCharcoalSoft),
                ) { Text("사진 선택", color = SmitGray) }
            }
        }

        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = bio,
            onValueChange = onBio,
            label = { Text("한 줄 소개 (선택)", color = SmitGray) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            colors = smitTextFieldColors(),
        )
        Spacer(Modifier.height(32.dp))
        SmitNextButton("시작하기", enabled = true, onClick = onComplete)
    }
}

@Composable
private fun StepTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleLarge, color = SmitCream, fontWeight = FontWeight.Bold)
}

@Composable
private fun SmitNextButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SmitMint, contentColor = SmitCharcoal),
        shape = MaterialTheme.shapes.large,
    ) {
        Text(label, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun smitTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SmitCream,
    unfocusedTextColor = SmitCream,
    focusedBorderColor = SmitMint,
    unfocusedBorderColor = SmitGray,
    cursorColor = SmitMint,
)

@Composable
private fun smitChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = SmitMint,
    selectedLabelColor = SmitCharcoal,
    containerColor = SmitCharcoalSoft,
    labelColor = SmitGray,
)
