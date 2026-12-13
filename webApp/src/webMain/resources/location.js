// Platform bridge used by both Kotlin/JS and Kotlin/Wasm.
const locationOptions = { enableHighAccuracy: true, timeout: 12000, maximumAge: 0 };

function rndIsPhoneBrowser() {
    return navigator.userAgentData?.mobile === true ||
        /Android.*Mobile|iPhone|iPod|Windows Phone/i.test(navigator.userAgent) ||
        (window.matchMedia("(pointer: coarse)").matches && Math.min(screen.width, screen.height) < 600);
}

function rndPhoneIsLandscape() {
    const type = screen.orientation?.type;
    if (type) return type.startsWith("landscape");
    if (typeof window.orientation === "number") return Math.abs(window.orientation) % 180 === 90;
    // A keyboard can make a portrait viewport wider than it is tall, without widening the screen.
    return window.matchMedia("(orientation: landscape)").matches &&
        window.innerWidth > Math.min(screen.width, screen.height);
}

function rndProtectPortraitLayout() {
    if (!rndIsPhoneBrowser()) return;
    const app = document.getElementById("web-app");
    const message = document.getElementById("portrait-message");
    const sync = () => {
        const landscape = rndPhoneIsLandscape();
        if (message.hidden === !landscape) return;
        app.toggleAttribute("inert", landscape);
        message.hidden = !landscape;
        if (landscape) message.focus();
    };
    screen.orientation?.addEventListener("change", sync);
    window.addEventListener("orientationchange", sync);
    window.addEventListener("resize", sync);
    sync();
}

rndProtectPortraitLayout();

function rndIsAppleMobileBrowser() {
    return /iPhone|iPad|iPod/i.test(navigator.userAgent) ||
        (/Macintosh/i.test(navigator.userAgent) && navigator.maxTouchPoints > 1);
}

// Checking the permission does not trigger a browser prompt.
async function rndNeedsLocationPrompt(onResult) {
    let ask = !!navigator.geolocation;
    if (ask && navigator.permissions?.query) {
        try {
            const permission = await navigator.permissions.query({ name: "geolocation" });
            ask = permission.state === "prompt";
        } catch {
            // Some browsers expose Permissions without supporting geolocation queries.
        }
    }
    onResult(ask);
}

function readTransitLocation(onFix) {
    return ({ coords, timestamp }) => {
        onFix(coords.latitude, coords.longitude, coords.accuracy, timestamp, coords.speed ?? -1);
    };
}

function rndWatchLocation(onFix, onError) {
    if (!navigator.geolocation) {
        onError(2);
        return -1;
    }
    return navigator.geolocation.watchPosition(readTransitLocation(onFix), error => onError(error.code), locationOptions);
}

function rndRefreshLocation(onFix, onError) {
    navigator.geolocation.getCurrentPosition(readTransitLocation(onFix), error => onError(error.code), locationOptions);
}

function rndClearLocation(watch) {
    navigator.geolocation.clearWatch(watch);
}

let phoneBack;

function rndInstallPhoneBack(onBack) {
    let enabled = false;
    let removing = false;
    let active = true;
    let marked = history.state?.rndTransitPhoneBack === true;

    function sync() {
        if (!active || removing) return;
        if (enabled && !marked) {
            // Keep one same-page entry while the app handles Back.
            history.pushState({ ...history.state, rndTransitPhoneBack: true }, "");
            marked = true;
        } else if (!enabled && marked) {
            removing = true;
            history.back();
        }
    }

    function onPop(event) {
        const wasMarked = marked;
        marked = event.state?.rndTransitPhoneBack === true;
        const pressedBack = wasMarked && !marked && !removing;
        removing = false;
        if (pressedBack && enabled) {
            onBack();
            requestAnimationFrame(sync);
        } else {
            sync();
        }
    }

    window.addEventListener("popstate", onPop);
    phoneBack = {
        setEnabled(next) {
            enabled = next;
            sync();
        },
        dispose() {
            active = false;
            window.removeEventListener("popstate", onPop);
        },
    };
}

function rndSetPhoneBackEnabled(enabled) {
    phoneBack?.setEnabled(enabled);
}

function rndRemovePhoneBack() {
    phoneBack?.dispose();
    phoneBack = undefined;
}
