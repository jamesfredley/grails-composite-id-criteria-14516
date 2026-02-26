package demo

import grails.gorm.transactions.Rollback
import grails.testing.mixin.integration.Integration
import spock.lang.Issue
import spock.lang.Specification

/**
 * Reproduces https://github.com/apache/grails-core/issues/14516
 *
 * UserRole has a composite key (user, role). In GORM 6, you could navigate
 * these composite key component associations inside criteria queries:
 *
 *   UserRole.createCriteria().list {
 *       projections { role { property('id') } }
 *       user { eq('id', userId) }
 *   }
 *
 * In GORM 7, this throws:
 *   IllegalArgumentException: Unable to locate Attribute with the given name [role]
 *     on ManagedType [demo.UserRole]
 *
 * The root cause is that JPA Metamodel's entityType.getAttribute() does not expose
 * composite ID components as regular attributes, unlike Hibernate's older API.
 */
@Integration
@Rollback
@Issue("https://github.com/apache/grails-core/issues/14516")
class CompositeIdCriteriaSpec extends Specification {

    def "projection on composite ID component association fails"() {
        given: "a user, role, and user-role mapping"
        def user = new User(username: "admin").save(flush: true)
        def role = new Role(authority: "ROLE_ADMIN").save(flush: true)
        new UserRole(user: user, role: role).save(flush: true)

        when: "querying with projections that navigate composite ID component associations"
        def roleIds = UserRole.createCriteria().list {
            projections {
                role {
                    property('id')
                }
            }
            user {
                eq('id', user.id)
            }
        }

        then: "the role ID is returned"
        roleIds.size() == 1
        roleIds[0] == role.id
    }

    def "restriction on composite ID component association fails"() {
        given: "a user, role, and user-role mapping"
        def user = new User(username: "editor").save(flush: true)
        def role = new Role(authority: "ROLE_EDITOR").save(flush: true)
        new UserRole(user: user, role: role).save(flush: true)

        when: "querying with restrictions on composite ID component associations"
        def results = UserRole.createCriteria().list {
            user {
                eq('username', 'editor')
            }
            role {
                eq('authority', 'ROLE_EDITOR')
            }
        }

        then: "the user-role is found"
        results.size() == 1
        results[0].user.id == user.id
        results[0].role.id == role.id
    }

    def "listing all roles for a user via composite ID criteria"() {
        given: "a user with multiple roles"
        def user = new User(username: "multiRole").save(flush: true)
        def role1 = new Role(authority: "ROLE_USER").save(flush: true)
        def role2 = new Role(authority: "ROLE_MANAGER").save(flush: true)
        new UserRole(user: user, role: role1).save(flush: true)
        new UserRole(user: user, role: role2).save(flush: true)

        when: "projecting role authorities for a specific user"
        def authorities = UserRole.createCriteria().list {
            projections {
                role {
                    property('authority')
                }
            }
            user {
                eq('id', user.id)
            }
        }

        then: "both role authorities are returned"
        authorities.size() == 2
        authorities.sort() == ['ROLE_MANAGER', 'ROLE_USER']
    }
}
