package ai.automatio.eclipse;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.jface.dialogs.InputDialog;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.handlers.HandlerUtil;

import java.util.UUID;

/** The commands of the plug-in. Each is in the view, in the menu of a text editor, or found with Quick Access. */
public final class Commands {
    private Commands() {}

    public static final class RunTask extends AbstractHandler {
        @Override
        public Object execute(ExecutionEvent event) {
            Screen.openView();
            return null;
        }
    }

    public static final class RunTaskWithSelection extends AbstractHandler {
        @Override
        public Object execute(ExecutionEvent event) {
            if (!(HandlerUtil.getCurrentSelection(event) instanceof ITextSelection selection) || selection.getText() == null || selection.getText().isBlank()) {
                MessageDialog.openInformation(Screen.shell(), "Automatio", "Select some text first.");
                return null;
            }
            String text = selection.getText();
            IEditorPart editor = HandlerUtil.getActiveEditor(event);
            String fileName = editor == null ? "without a name" : editor.getEditorInput().getName();
            String typed = ask("Run Automatio Task with Selection", String.format(
                "What should the agent do with this text?%n%nThe selected text (%,d characters) and the name of its file are sent to automatio.ai.", text.length()));
            if (typed != null) {
                Screen.startTask(Documents.goalWithSelection(typed, fileName, text), Documents.title(typed), UUID.randomUUID().toString(), Screen::openView);
            }
            return null;
        }
    }

    public static final class ReadPage extends AbstractHandler {
        @Override
        public Object execute(ExecutionEvent event) {
            String typed = ask("Read Web Page with Automatio", "Address of a public page:");
            if (typed == null) return null;
            String url = Documents.webAddress(typed);
            if (url == null) {
                MessageDialog.openWarning(Screen.shell(), "Automatio", "This is not a web address: " + typed);
                return null;
            }
            Screen.inBackground("Reading " + url, () -> Activator.get().api().readPage(url),
                page -> Screen.openMarkdown(page.title() == null ? url : page.title(), Documents.page(page)));
            return null;
        }
    }

    public static final class Search extends AbstractHandler {
        @Override
        public Object execute(ExecutionEvent event) {
            String query = ask("Search the Web with Automatio", "What are you looking for?");
            if (query == null) return null;
            Screen.inBackground("Searching the web", () -> Activator.get().api().search(query),
                hits -> Screen.openMarkdown(query, Documents.hits(query, hits)));
            return null;
        }
    }

    public static final class SetKey extends AbstractHandler {
        @Override
        public Object execute(ExecutionEvent event) {
            KeyDialog dialog = new KeyDialog(Screen.shell());
            if (dialog.open() != Window.OK || dialog.getValue().isBlank()) return null;
            String key = dialog.getValue().strip();
            Screen.inBackground("Checking the Automatio API key", () -> {
                new AutomatioApi(key).testKey();
                Activator.get().saveKey(key);
                return null;
            }, saved -> MessageDialog.openInformation(Screen.shell(), "Automatio", "Your API key works and is saved."));
            return null;
        }
    }

    private static final class KeyDialog extends InputDialog {
        KeyDialog(Shell parent) {
            super(parent, "Automatio API Key", "Make a key at " + AutomatioApi.KEYS_URL
                + "\nTick Agent runs for tasks, and Data tools for search and pages.", "", null);
        }

        @Override
        protected int getInputTextStyle() {
            return SWT.SINGLE | SWT.BORDER | SWT.PASSWORD;
        }
    }

    private static String ask(String title, String question) {
        InputDialog dialog = new InputDialog(Screen.shell(), title, question, "", null);
        return dialog.open() == Window.OK && !dialog.getValue().isBlank() ? dialog.getValue().strip() : null;
    }
}
