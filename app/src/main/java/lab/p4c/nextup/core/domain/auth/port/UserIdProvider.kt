package lab.p4c.nextup.core.domain.auth.port

interface UserIdProvider {
     fun getUserId(): String?
}
