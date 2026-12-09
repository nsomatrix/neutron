/*
 *  Neutron
 *
 *  It is licensed under the following two licenses as alternatives:
 *    1. GNU Lesser General Public License (the "LGPL") version 2.1 or any newer version
 *    2. Apache License (the "AL") Version 2.0
 *
 *  You may not use this file except in compliance with at least one of
 *  the above two licenses.
 *
 *  You may obtain a copy of the LGPL at
 *      http://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt
 *
 *  You may obtain a copy of the AL at
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the LGPL or the AL for the specific language governing permissions and
 *  limitations.
 */

package org.neutron.app.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;

/**
 * Centralized internationalization (i18n) utility backed by UTF-8 {@link ResourceBundle}s.
 */
public final class I18n {

    public static final String SYSTEM_LANGUAGE = "system";
    private static final String BUNDLE_NAME = "i18n.messages";

    public static final class LanguageOption {
        private final String code;
        private final String displayName;

        public LanguageOption(String code, String displayName) {
            this.code = code;
            this.displayName = displayName;
        }

        public String getCode() {
            return code;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private static final class BundleState {
        final Locale locale;
        final ResourceBundle bundle;

        BundleState(Locale locale, ResourceBundle bundle) {
            this.locale = locale;
            this.bundle = bundle;
        }
    }

    private static final List<LanguageOption> SUPPORTED_LANGUAGES = Collections.unmodifiableList(Arrays.asList(
            new LanguageOption("en", "English"),
            new LanguageOption("es", "Español"),
            new LanguageOption("id", "Bahasa Indonesia"),
            new LanguageOption("ms", "Bahasa Melayu"),
            new LanguageOption("pt-BR", "Português"),
            new LanguageOption("vi", "Tiếng Việt")
    ));

    private static final ResourceBundle.Control UTF8_CONTROL = new ResourceBundle.Control() {
        @Override
        public String toBundleName(String baseName, Locale locale) {
            // Java 8 maps "id" to legacy "in"; normalize to "id" so messages_id.properties resolves on all JDKs.
            if ("in".equals(locale.getLanguage())) {
                StringBuilder sb = new StringBuilder(baseName).append("_id");
                if (!locale.getScript().isEmpty()) {
                    sb.append('_').append(locale.getScript());
                }
                if (!locale.getCountry().isEmpty()) {
                    sb.append('_').append(locale.getCountry());
                }
                if (!locale.getVariant().isEmpty()) {
                    sb.append('_').append(locale.getVariant());
                }
                return sb.toString();
            }
            return super.toBundleName(baseName, locale);
        }

        @Override
        public List<String> getFormats(String baseName) {
            return FORMAT_PROPERTIES;
        }

        @Override
        public Locale getFallbackLocale(String baseName, Locale locale) {
            // Fall back directly to the root bundle (messages.properties) rather than the JVM default locale.
            return null;
        }

        @Override
        public ResourceBundle newBundle(String baseName, Locale locale, String format,
                ClassLoader loader, boolean reload)
                throws IllegalAccessException, InstantiationException, IOException {
            if (!"java.properties".equals(format)) {
                return null;
            }
            String bundleName = toBundleName(baseName, locale);
            String resourceName = toResourceName(bundleName, "properties");
            InputStream stream = null;
            if (reload) {
                URL url = loader.getResource(resourceName);
                if (url != null) {
                    URLConnection connection = url.openConnection();
                    if (connection != null) {
                        connection.setUseCaches(false);
                        stream = connection.getInputStream();
                    }
                }
            } else {
                stream = loader.getResourceAsStream(resourceName);
            }
            if (stream == null) {
                return null;
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return new PropertyResourceBundle(reader);
            }
        }
    };

    private static final Locale INITIAL_SYSTEM_DISPLAY_LOCALE = Locale.getDefault(Locale.Category.DISPLAY);
    private static volatile BundleState state;

    private I18n() {
    }

    public static synchronized void init(String languageTag) {
        Locale resolved = resolveLocale(languageTag);
        ResourceBundle loaded = ResourceBundle.getBundle(
                BUNDLE_NAME, resolved, I18n.class.getClassLoader(), UTF8_CONTROL);
        state = new BundleState(resolved, loaded);
        Locale.setDefault(Locale.Category.DISPLAY, resolved);
    }

    public static Locale resolveLocale(String languageTag) {
        if (languageTag == null || languageTag.trim().isEmpty()
                || SYSTEM_LANGUAGE.equalsIgnoreCase(languageTag.trim())) {
            return INITIAL_SYSTEM_DISPLAY_LOCALE;
        }
        Locale parsed = Locale.forLanguageTag(languageTag.trim());
        if (parsed.getLanguage().isEmpty()) {
            return Locale.ENGLISH;
        }
        return parsed;
    }

    public static Locale getCurrentLocale() {
        return getState().locale;
    }

    public static List<LanguageOption> getSupportedLanguages() {
        return SUPPORTED_LANGUAGES;
    }

    public static String get(String key) {
        if (key == null) {
            return "!null!";
        }
        BundleState current = getState();
        try {
            return current.bundle.getString(key);
        } catch (MissingResourceException e) {
            return "!" + key + "!";
        }
    }

    public static String format(String key, Object... args) {
        if (key == null) {
            return "!null!";
        }
        BundleState current = getState();
        String pattern;
        try {
            pattern = current.bundle.getString(key);
        } catch (MissingResourceException e) {
            return "!" + key + "!";
        }
        return new MessageFormat(pattern, current.locale).format(args == null ? new Object[0] : args);
    }

    private static BundleState getState() {
        BundleState current = state;
        if (current == null) {
            init(SYSTEM_LANGUAGE);
            current = state;
        }
        return current;
    }
}
