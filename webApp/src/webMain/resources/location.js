// Platform bridge used by both Kotlin/JS and Kotlin/Wasm.
const locationOptions = { enableHighAccuracy: true, timeout: 12000, maximumAge: 0 };

function rndIsPhoneBrowser() {
    return navigator.userAgentData?.mobile === true ||
        /Android.*Mobile|iPhone|iPod|Windows Phone/i.test(navigator.userAgent) ||
        window.matchMedia("(max-width: 599px) and (pointer: coarse)").matches;
}

function rndIsAppleMobileBrowser() {
    return /iPhone|iPad|iPod/i.test(navigator.userAgent) ||
        (/Macintosh/i.test(navigator.userAgent) && navigator.maxTouchPoints > 1);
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
