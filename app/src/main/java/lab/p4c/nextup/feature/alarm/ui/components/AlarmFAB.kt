package lab.p4c.nextup.feature.alarm.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import lab.p4c.nextup.app.ui.components.ThrottleFloatingActionButton

/** 알람 목록에서 항상 접근할 수 있는 추가 버튼. */
@Composable
fun AlarmFAB(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme

    ThrottleFloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = c.primary,
        contentColor = c.onPrimary,
        modifier = modifier
    ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = "알람 추가")
    }
}
