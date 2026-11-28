package org.delcom.ifs25051springbootcashflow;

import com.vaadin.flow.server.AppShellSettings;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AppShellTest {

    @Test
    void configurePageSetsDefaultTitleInInitialHtml() {
        AppShellSettings settings = mock(AppShellSettings.class);

        new App().configurePage(settings);

        verify(settings).setPageTitle("Cashflow");
    }
}
