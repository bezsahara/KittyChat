package org.bezsahara.kittychat.classes


class Permission(
    val name: String,
    data: String?
) {
//    val name: String
//    val

    fun toDBString(): String {
        return name
    }


    companion object {
        val Admin = Permission("Admin", null)
        val User = Permission("User", null)
        val Blocked = Permission("Blocked", null)

        fun fromString(str: String): Permission {
            return when (str) {
                "Admin" -> Admin
                "User" -> User
                "Blocked" -> Blocked
                else -> error("Unknown permission")
            }
        }
    }
}