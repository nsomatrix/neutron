package org.neutron.app.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.HashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class I18nTest {

    private Locale originalDisplayLocale;

    @Before
    public void setUp() {
        originalDisplayLocale = Locale.getDefault(Locale.Category.DISPLAY);
    }

    @After
    public void tearDown() {
        Locale.setDefault(Locale.Category.DISPLAY, originalDisplayLocale);
        I18n.init("en");
    }

    @Test
    public void testEnglishBundleAndFormatting() {
        I18n.init("en");
        assertEquals("Run", I18n.get("menu.run"));
        assertEquals("Config", I18n.get("menu.config"));
        assertEquals("Custom (60 FPS)", I18n.format("menu.controls.fps.custom_value", 60));
    }

    @Test
    public void testSpanishBundleAndUtf8Decoding() {
        I18n.init("es");
        assertEquals("Ejecutar", I18n.get("menu.run"));
        assertEquals("Configuración", I18n.get("menu.config"));
        assertEquals("¿Confirmar?", I18n.get("common.question"));
        assertEquals("Personalizado (60 FPS)", I18n.format("menu.controls.fps.custom_value", 60));
    }

    @Test
    public void testAllRequestedLanguagesLoadCorrectly() {
        I18n.init("id");
        assertEquals("Jalankan", I18n.get("menu.run"));

        I18n.init("ms");
        assertEquals("Tetapan Video", I18n.get("menu.config.video_settings"));

        I18n.init("pt-BR");
        assertEquals("Configurações", I18n.get("menu.config"));

        I18n.init("vi");
        assertEquals("Ngôn ngữ", I18n.get("menu.misc.language"));
    }

    @Test
    public void testMissingAndNullKeysReturnSafeMarkers() {
        I18n.init("en");
        assertEquals("!non.existent.key!", I18n.get("non.existent.key"));
        assertEquals("!null!", I18n.get(null));
        assertEquals("!null!", I18n.format(null, "arg"));
    }

    @Test
    public void testResolveLocaleAndUngroupedDimensions() {
        assertEquals(I18n.resolveLocale("system"), I18n.resolveLocale(null));
        assertEquals(I18n.resolveLocale("system"), I18n.resolveLocale("   "));
        assertEquals(I18n.resolveLocale("system"), I18n.resolveLocale("SYSTEM"));
        assertEquals(Locale.forLanguageTag("pt-BR"), I18n.resolveLocale(" pt-BR "));
        assertEquals(Locale.ENGLISH, I18n.resolveLocale("???"));

        I18n.init("en");
        assertEquals("Device resolution: 1280x720",
                I18n.format("status.device_resolution", String.valueOf(1280), String.valueOf(720)));
        I18n.init("es");
        assertEquals("Resolución del dispositivo: 1280x720",
                I18n.format("status.device_resolution", String.valueOf(1280), String.valueOf(720)));
    }

    @Test
    public void testExplicitEnglishDoesNotLeakJvmDefaultLocale() {
        Locale.setDefault(Locale.Category.DISPLAY, new Locale("es"));
        I18n.init("en");
        assertEquals("Run", I18n.get("menu.run"));
        assertEquals("Config", I18n.get("menu.config"));
    }

    @Test
    public void testAllBundlesHaveCompleteKeyParity() throws IOException {
        Properties base = loadUtf8Properties("i18n/messages.properties");
        assertFalse("Base messages.properties must not be empty", base.isEmpty());
        validateMessageFormats("i18n/messages.properties", Locale.ENGLISH, base);

        for (I18n.LanguageOption option : I18n.getSupportedLanguages()) {
            if ("en".equals(option.getCode())) {
                continue;
            }
            String resource = "i18n/messages_" + option.getCode().replace('-', '_') + ".properties";
            Properties localized = loadUtf8Properties(resource);

            Set<String> missing = new HashSet<>(base.stringPropertyNames());
            missing.removeAll(localized.stringPropertyNames());
            assertTrue("Missing keys in " + resource + ": " + missing, missing.isEmpty());

            Set<String> extra = new HashSet<>(localized.stringPropertyNames());
            extra.removeAll(base.stringPropertyNames());
            assertTrue("Extra keys in " + resource + ": " + extra, extra.isEmpty());

            validateMessageFormats(resource, Locale.forLanguageTag(option.getCode()), localized, base);
        }
    }

    private void validateMessageFormats(String resource, Locale locale, Properties props) {
        validateMessageFormats(resource, locale, props, null);
    }

    private void validateMessageFormats(String resource, Locale locale, Properties props, Properties base) {
        Pattern placeholder = Pattern.compile("\\{\\d+\\}");
        for (String key : props.stringPropertyNames()) {
            String value = props.getProperty(key);
            assertNotNull("Null value for key " + key + " in " + resource, value);
            assertFalse("Empty value for key " + key + " in " + resource, value.trim().isEmpty());
            assertTrue("Stray single quote in " + key + " of " + resource, value.indexOf('\'') < 0);
            Matcher m = placeholder.matcher(value);
            if (m.find()) {
                // Must compile cleanly as a MessageFormat pattern without unescaped stray single quotes
                MessageFormat mf = new MessageFormat(value, locale);
                assertTrue("Expected at least 1 format slot for " + key + " in " + resource,
                        mf.getFormatsByArgumentIndex().length > 0);
            }
            if (base != null) {
                Set<String> expectedSlots = extractPlaceholders(placeholder, base.getProperty(key));
                Set<String> actualSlots = extractPlaceholders(placeholder, value);
                assertEquals("Placeholder mismatch for key " + key + " in " + resource, expectedSlots, actualSlots);
            }
        }
    }

    private Set<String> extractPlaceholders(Pattern placeholder, String value) {
        Set<String> slots = new HashSet<>();
        Matcher m = placeholder.matcher(value);
        while (m.find()) {
            slots.add(m.group());
        }
        return slots;
    }

    private Properties loadUtf8Properties(String resourcePath) throws IOException {
        Properties props = new Properties();
        try (InputStream is = I18n.class.getClassLoader().getResourceAsStream(resourcePath)) {
            assertNotNull("Resource not found: " + resourcePath, is);
            try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        }
        return props;
    }
}

