package ai.automatio.eclipse;

import ai.automatio.eclipse.AutomatioApi.ApiException;

import org.eclipse.core.resources.IStorage;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.PlatformObject;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorDescriptor;
import org.eclipse.ui.IPersistableElement;
import org.eclipse.ui.IStorageEditorInput;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.editors.text.EditorsUI;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/** Work in the background and what the user gets to see of it. */
final class Screen {
    private Screen() {}

    interface Work<T> {
        T run() throws ApiException;
    }

    /** Runs {@code work} as a job and gives its answer to {@code then} on the thread of the user interface. */
    static <T> void inBackground(String name, Work<T> work, Consumer<T> then) {
        Job job = new Job(name) {
            @Override
            protected IStatus run(IProgressMonitor monitor) {
                monitor.beginTask(name, IProgressMonitor.UNKNOWN);
                try {
                    T answer = work.run();
                    if (!monitor.isCanceled()) onScreen(() -> then.accept(answer));
                } catch (ApiException error) {
                    if (!monitor.isCanceled()) onScreen(() -> MessageDialog.openError(shell(), "Automatio", error.getMessage()));
                }
                return Status.OK_STATUS;
            }

            @Override
            protected void canceling() {
                Thread thread = getThread();
                if (thread != null) thread.interrupt();
            }
        };
        job.setUser(true);
        job.schedule();
    }

    static void startTask(String goal, String title, String requestId, Runnable then) {
        if (goal.length() > AutomatioApi.LONGEST_GOAL) {
            MessageDialog.openWarning(shell(), "Automatio",
                String.format("A task holds up to %,d characters, and this one has %,d. Take a smaller part.", AutomatioApi.LONGEST_GOAL, goal.length()));
            return;
        }
        inBackground("Starting the Automatio task", () -> {
            Activator.get().tasks().start(goal, title, requestId);
            return null;
        }, done -> then.run());
    }

    static void onScreen(Runnable work) {
        Display display = PlatformUI.isWorkbenchRunning() ? PlatformUI.getWorkbench().getDisplay() : null;
        if (display != null && !display.isDisposed()) display.asyncExec(work);
    }

    static Shell shell() {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        return window == null ? null : window.getShell();
    }

    static IWorkbenchPage page() {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        return window == null ? null : window.getActivePage();
    }

    static void openView() {
        IWorkbenchPage page = page();
        if (page == null) return;
        try {
            page.showView(TaskView.ID);
        } catch (PartInitException error) {
            MessageDialog.openError(shell(), "Automatio", error.getMessage());
        }
    }

    /** Opens the text read-only in the editor this Eclipse has for Markdown, or else in the text editor. */
    static void openMarkdown(String title, String text) {
        IWorkbenchPage page = page();
        if (page == null) return;
        TextInput input = new TextInput(Documents.fileName(title), text);
        IEditorDescriptor editor = PlatformUI.getWorkbench().getEditorRegistry().getDefaultEditor(input.getName());
        try {
            page.openEditor(input, editor != null && editor.isInternal() ? editor.getId() : EditorsUI.DEFAULT_TEXT_EDITOR_ID);
        } catch (PartInitException error) {
            MessageDialog.openError(shell(), "Automatio", error.getMessage());
        }
    }

    /** A text that lives in memory. */
    private static final class TextInput extends PlatformObject implements IStorageEditorInput, IStorage {
        private final String name;
        private final String text;

        TextInput(String name, String text) {
            this.name = name;
            this.text = text;
        }

        @Override
        public IStorage getStorage() {
            return this;
        }

        @Override
        public InputStream getContents() throws CoreException {
            return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getToolTipText() {
            return name;
        }

        @Override
        public IPath getFullPath() {
            return null;
        }

        @Override
        public boolean isReadOnly() {
            return true;
        }

        @Override
        public boolean exists() {
            return true;
        }

        @Override
        public ImageDescriptor getImageDescriptor() {
            return null;
        }

        @Override
        public IPersistableElement getPersistable() {
            return null;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof TextInput input && name.equals(input.name) && text.equals(input.text);
        }

        @Override
        public int hashCode() {
            return name.hashCode() * 31 + text.hashCode();
        }
    }
}
