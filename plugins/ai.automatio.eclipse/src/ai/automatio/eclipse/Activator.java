package ai.automatio.eclipse;

import org.eclipse.equinox.security.storage.ISecurePreferences;
import org.eclipse.equinox.security.storage.SecurePreferencesFactory;
import org.eclipse.equinox.security.storage.StorageException;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;

import ai.automatio.eclipse.AutomatioApi.ApiException;

import java.io.IOException;

/** Holds the list of tasks and the API key for the time the plug-in runs. */
public final class Activator extends AbstractUIPlugin {
    static final String ID = "ai.automatio.eclipse";
    private static final String KEY = "apiKey";

    private static Activator instance;
    private TaskList tasks;

    static Activator get() {
        return instance;
    }

    @Override
    public void start(BundleContext context) throws Exception {
        super.start(context);
        instance = this;
        tasks = new TaskList(getStateLocation().append("tasks.json").toFile().toPath(), this::api);
    }

    @Override
    public void stop(BundleContext context) throws Exception {
        tasks.stop();
        instance = null;
        super.stop(context);
    }

    TaskList tasks() {
        return tasks;
    }

    /** The key lives in the secure storage of Eclipse, never in the workspace. */
    AutomatioApi api() throws ApiException {
        String key;
        try {
            key = storage().get(KEY, "");
        } catch (StorageException error) {
            throw new ApiException("Eclipse could not open its secure storage: " + error.getMessage(), 401);
        }
        if (key.isBlank()) throw new ApiException("Set your API key first: the key button in the Automatio view.", 401);
        return new AutomatioApi(key);
    }

    void saveKey(String key) throws ApiException {
        try {
            storage().put(KEY, key, true);
            storage().flush();
        } catch (StorageException | IOException error) {
            throw new ApiException("Eclipse could not save the key in its secure storage: " + error.getMessage(), 500);
        }
    }

    private static ISecurePreferences storage() {
        return SecurePreferencesFactory.getDefault().node(ID);
    }
}
