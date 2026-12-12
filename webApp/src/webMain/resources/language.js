// Compose resources pick their language from navigator.languages.
// rndSetAppLanguage lets the app's language setting override it; null restores the browser's.
(function () {
    var browserLanguages = Object.getOwnPropertyDescriptor(Navigator.prototype, "languages");
    var appLanguage = null;
    Object.defineProperty(Navigator.prototype, "languages", Object.assign({}, browserLanguages, {
        get: function () {
            return appLanguage ? [appLanguage] : browserLanguages.get.apply(this);
        }
    }));
    window.rndSetAppLanguage = function (tag) {
        appLanguage = tag || null;
        document.documentElement.lang = appLanguage || "en";
    };
})();
