package dev.kerolos.intellij.springprops.nav;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.util.xmlb.XmlSerializerUtil;
import org.jetbrains.annotations.NotNull;

/** Application-level persisted user settings; retrieve with {@link #getInstance()}. */
@State(
    name = "SpringPropertiesNavigatorSettings",
    storages = @Storage("spring-properties-navigator.xml")
)
public final class SpringPropertiesNavigatorSettings
    implements PersistentStateComponent<SpringPropertiesNavigatorSettings.State> {

    // Public fields are required by the IntelliJ XML serializer.
    public static final class State {
        public boolean suppressUnresolvedWarnings = true;
        public boolean showGutterIcons = true;
    }

    private final State state = new State();

    public static SpringPropertiesNavigatorSettings getInstance() {
        return ApplicationManager.getApplication().getService(SpringPropertiesNavigatorSettings.class);
    }

    @Override
    public @NotNull State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull State state) {
        XmlSerializerUtil.copyBean(state, this.state);
    }

    public boolean isSuppressUnresolvedWarnings() {
        return state.suppressUnresolvedWarnings;
    }

    public void setSuppressUnresolvedWarnings(boolean value) {
        state.suppressUnresolvedWarnings = value;
    }

    public boolean isShowGutterIcons() {
        return state.showGutterIcons;
    }

    public void setShowGutterIcons(boolean value) {
        state.showGutterIcons = value;
    }
}
