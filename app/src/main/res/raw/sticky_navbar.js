(function() {

    if (window.isDesktopMode()) {
        (() => {
          const waitForBanner = () => new Promise(resolve => {
            const existing = document.querySelector('div[role="banner"]');
            if (existing) return resolve(existing);

            new MutationObserver((mutations, obs) => {
              for (const { addedNodes } of mutations) {
                for (const node of addedNodes) {
                  if (node.nodeType === 1 && node.matches('div[role="banner"]')) {
                    obs.disconnect();
                    return resolve(node);
                  }
                }
              }
            }).observe(document.body, { childList: true, subtree: true });
          });

          const forceFixed = el => {
            if (el?.classList.contains('xixxii4')) {
              el.style.setProperty('position', 'fixed', 'important');
            }
          };

          waitForBanner().then(banner => {
            const style = document.createElement('style');
            style.textContent = `
              div[role="banner"].xixxii4,
              div[role="banner"] .xixxii4 {
                position: fixed !important;
              }
            `;
            document.head.appendChild(style);

            forceFixed(banner);
            banner.querySelectorAll('.xixxii4').forEach(forceFixed);

            new MutationObserver(mutations => {
              for (const m of mutations) {
                if (m.type === 'childList') {
                  m.addedNodes.forEach(n => {
                    forceFixed(n);
                    n.querySelectorAll?.('.xixxii4')?.forEach(forceFixed);
                  });
                } else if (m.type === 'attributes' && m.attributeName === 'class') {
                  forceFixed(m.target);
                }
              }
            }).observe(banner, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
          });
        })();
        return;
    }

    // Down the feed Facebook slides its top bar away (transform: translateY(-its height), then
    // position: absolute !important, inline; read 2026-12-15): each time it does, the bar is put
    // back, fixed at the top. Back up the feed it brings the bar in from above it: translateY(-its
    // height), a forced layout, then a 200 ms transition to none, which the put-back alone still
    // played (the bar slid down on every swipe up, read on the phone 2026-12-15): its transition is
    // pinned off too. Set only when different, so the watch doesn't wake itself.
    const watchedBars = new WeakSet();
    const PINNED = { position: 'fixed', top: '0px', transform: 'none', transition: 'none' };
    const keepOnScreen = bar => {
        for (const [property, value] of Object.entries(PINNED)) {
            if (bar.style.getPropertyValue(property) !== value || bar.style.getPropertyPriority(property) !== 'important') {
                bar.style.setProperty(property, value, 'important');
            }
        }
        if (watchedBars.has(bar)) return;
        watchedBars.add(bar);
        new MutationObserver(() => keepOnScreen(bar)).observe(bar, { attributes: true, attributeFilter: ['style'] });
    };

    const applyStyles = () => {
        const navbar = document.querySelector('div[data-tti-phase="-1"][data-mcomponent="MContainer"][data-type="container"][data-focusable="true"].m');
        const tabbar = document.querySelector('div[role="tablist"][data-tti-phase="-1"][data-type="container"][data-mcomponent="MContainer"].m');
        const scroller = document.querySelector('div[data-type="vscroller"][data-is-pull-to-refresh-allowed="true"]');

        const hasLogo = navbar?.querySelector('div[aria-label*="Facebook"]');
        const hasFeed = tabbar?.querySelector('div[aria-label*="feed"]');

        // Since 2026-12-15 some accounts get the tab bar inside Facebook's own top bar
        // (.fixed-container.top), with the list padded for both by the server: moved under that bar
        // and offset again, the tab bar left a see-through band under the header (the resting
        // pull-to-refresh spinner showed through it) and the feed a gap above it. Then the tab bar, the list and
        // the spinner stay as Facebook has them, and only that bar is kept on screen.
        const facebooksBar = tabbar?.closest('.fixed-container');
        const pinnedByFacebook = !!facebooksBar;
        if (hasFeed && pinnedByFacebook) keepOnScreen(facebooksBar);

        const navbarHeight = navbar ? parseFloat(getComputedStyle(navbar).height) || parseFloat(navbar.style.height) || 0 : 0;
        const tabbarHeight = tabbar ? parseFloat(getComputedStyle(tabbar).height) || parseFloat(tabbar.style.height) || 0 : 0;

        if (hasLogo && !pinnedByFacebook) Object.assign(navbar.style, {
            position: 'fixed',
            top: '0',
            left: '0',
            width: '100%',
            zIndex: '1000',
            pointerEvents: 'auto'
        });

        if (hasFeed && !pinnedByFacebook) Object.assign(tabbar.style, {
            position: 'fixed',
            top: hasLogo ? navbarHeight + 'px' : '',
            left: '0',
            width: '100%',
            zIndex: '999',
            pointerEvents: 'auto'
        });

        if (scroller && !pinnedByFacebook) {
            const offset = (hasLogo ? navbarHeight : 0) + (hasFeed ? tabbarHeight : 0);
            const scrollContent = scroller.querySelector(':scope > div:not(.pull-to-refresh-spinner-container)');
            scrollContent ? scrollContent.style.marginTop = offset + 'px' : scroller.style.paddingTop = offset + 'px';

            if (window.isFeed()) scroller.style.paddingBottom = '0';

            const spinnerContainer = scroller.querySelector('.pull-to-refresh-spinner-container');
            if (spinnerContainer) Object.assign(spinnerContainer.style, {
                zIndex: '1001',
            });

            const spinner = scroller.querySelector('.pull-to-refresh-spinner');
            if (spinner) spinner.style.margin = '0 auto';
        }

        Object.assign(document.body.style, {
            paddingTop: '0',
            marginTop: '0',
            overflow: 'visible',
            height: '100%'
        });
    };

    applyStyles();
    new MutationObserver(applyStyles).observe(document.body, { childList: true, subtree: true });
})();