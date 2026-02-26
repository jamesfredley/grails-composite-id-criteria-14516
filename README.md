# Reproducer: Composite ID Criteria Projection Regression (#14516)

**Issue**: https://github.com/apache/grails-core/issues/14516
**Fix PR**: https://github.com/apache/grails-core/pull/15462

## Problem

When a domain class uses a composite key (`id composite: ['user', 'role']`), navigating
the composite key component associations inside criteria queries fails with:

```
IllegalArgumentException: Unable to locate Attribute with the given name [role]
  on ManagedType [demo.UserRole]
```

This worked in GORM 6 but broke in GORM 7 because the criteria builder switched to
JPA Metamodel's `entityType.getAttribute()`, which does not expose composite ID components
as regular attributes.

## Broken Pattern

```groovy
class UserRole implements Serializable {
    User user
    Role role
    static mapping = { id composite: ['user', 'role'] }
}

// This throws in GORM 7:
UserRole.createCriteria().list {
    projections {
        role { property('id') }
    }
    user {
        eq('id', userId)
    }
}
```

## Root Cause

`AbstractHibernateCriteriaBuilder.invokeMethod()` calls
`entityType.getAttribute(name)` to determine if a property is an association,
embedded, etc. For composite ID components, the JPA Metamodel throws
`IllegalArgumentException` because these properties are part of the ID class,
not regular entity attributes.

## Fix

Catch the `IllegalArgumentException` from `getAttribute()` and fall back to
checking if the property type is a managed entity via `metamodel.entity()`.
If it is, treat the property as an association (same code path as
`attribute.isAssociation()`), allowing criteria navigation into composite
key component associations.

## Running the Tests

```bash
./gradlew integrationTest
```

The integration tests in `CompositeIdCriteriaSpec` demonstrate three scenarios:
1. Projection on composite ID component association
2. Restriction on composite ID component association
3. Listing roles for a user via composite ID criteria projection
