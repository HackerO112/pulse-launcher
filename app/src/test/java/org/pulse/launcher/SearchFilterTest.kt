package org.pulse.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.pulse.launcher.ui.search.SearchFilter

class SearchFilterTest {

    @Test
    fun allSearchesBothLocalProviders() {
        assertTrue(SearchFilter.ALL.includesContacts)
        assertTrue(SearchFilter.ALL.includesFiles)
    }

    @Test
    fun focusedFiltersSkipUnrelatedProviders() {
        assertFalse(SearchFilter.APPS.includesContacts)
        assertFalse(SearchFilter.APPS.includesFiles)
        assertTrue(SearchFilter.CONTACTS.includesContacts)
        assertFalse(SearchFilter.CONTACTS.includesFiles)
        assertFalse(SearchFilter.FILES.includesContacts)
        assertTrue(SearchFilter.FILES.includesFiles)
        assertFalse(SearchFilter.SETTINGS.includesContacts)
        assertFalse(SearchFilter.SETTINGS.includesFiles)
    }
}
