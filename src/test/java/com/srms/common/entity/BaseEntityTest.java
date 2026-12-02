package com.srms.common.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class BaseEntityTest {

    private static class SampleEntity extends BaseEntity {
    }

    private static SampleEntity withId(Long id) {
        SampleEntity entity = new SampleEntity();
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    @Test
    void newEntityHasNoId() {
        assertThat(new SampleEntity().isNew()).isTrue();
    }

    @Test
    void entitiesWithSameIdAreEqual() {
        assertThat(withId(1L)).isEqualTo(withId(1L));
        assertThat(withId(1L).hashCode()).isEqualTo(withId(1L).hashCode());
    }

    @Test
    void entitiesWithDifferentIdsAreNotEqual() {
        assertThat(withId(1L)).isNotEqualTo(withId(2L));
    }

    @Test
    void unsavedEntitiesAreNeverEqualToEachOther() {
        assertThat(new SampleEntity()).isNotEqualTo(new SampleEntity());
    }
}
