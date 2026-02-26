package demo

class UserRole implements Serializable {
    User user
    Role role

    static mapping = {
        id composite: ['user', 'role']
        version false
    }

    boolean equals(other) {
        if (other instanceof UserRole) {
            other.user?.id == user?.id && other.role?.id == role?.id
        }
    }

    int hashCode() {
        def builder = new HashCodeBuilder()
        if (user) builder.append(user.id)
        if (role) builder.append(role.id)
        builder.toHashCode()
    }
}
