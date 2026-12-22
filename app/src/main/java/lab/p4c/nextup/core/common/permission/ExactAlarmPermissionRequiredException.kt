package lab.p4c.nextup.core.common.permission

class ExactAlarmPermissionRequiredException(cause: Throwable? = null) : IllegalStateException(
    "‘정확한 알람’ 권한이 꺼져 있습니다. 설정 > 권한 설정에서 허용해 주세요.",
    cause,
)
