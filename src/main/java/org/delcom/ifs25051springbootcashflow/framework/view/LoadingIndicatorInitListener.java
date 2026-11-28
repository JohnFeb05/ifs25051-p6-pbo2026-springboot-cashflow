package org.delcom.ifs25051springbootcashflow.framework.view;

import com.vaadin.flow.component.page.LoadingIndicatorConfiguration;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Konfigurasi indikator loading global untuk tindakan yang memerlukan waktu tunggu.
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            LoadingIndicatorConfiguration conf = uiEvent.getUI().getLoadingIndicatorConfiguration();
            conf.setApplyDefaultTheme(true);
            conf.setFirstDelay(150);
            conf.setSecondDelay(600);
            conf.setThirdDelay(1500);

            // Indikator koneksi berada di luar view; jadikan landmark sendiri agar
            // lolos aturan Axe "region" (semua konten harus berada dalam landmark).
            uiEvent.getUI().getPage().executeJs(
                    "const mark = () => {" +
                    "  document.querySelectorAll('vaadin-connection-indicator').forEach(el => {" +
                    "    if (!el.hasAttribute('role')) {" +
                    "      el.setAttribute('role', 'region');" +
                    "      el.setAttribute('aria-label', 'Status koneksi');" +
                    "    }" +
                    "  });" +
                    "};" +
                    "mark();" +
                    "new MutationObserver(mark).observe(document.body, { childList: true });");
        });
    }
}