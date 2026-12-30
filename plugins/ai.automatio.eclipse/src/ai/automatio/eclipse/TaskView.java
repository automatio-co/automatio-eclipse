package ai.automatio.eclipse;

import ai.automatio.eclipse.TaskList.Entry;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.notifications.NotificationPopup;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.KeyListener;
import org.eclipse.swt.events.SelectionListener;
import org.eclipse.swt.program.Program;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.part.ViewPart;

import java.util.UUID;
import java.util.function.Function;

/** The view: a field for a task, and the list of the last ones. */
public final class TaskView extends ViewPart implements TaskList.Listener {
    static final String ID = "ai.automatio.eclipse.tasks";

    private Text goal;
    private Button run;
    private TableViewer table;
    /** Stays the same until the text changes, so a second press after a lost answer starts no second task. */
    private String requestId = UUID.randomUUID().toString();

    @Override
    public void createPartControl(Composite parent) {
        GridLayoutFactory.fillDefaults().margins(6, 6).numColumns(2).applyTo(parent);

        goal = new Text(parent, SWT.MULTI | SWT.WRAP | SWT.BORDER | SWT.V_SCROLL);
        goal.setMessage("What should the agent do?");
        goal.setToolTipText("The agent works at automatio.ai and does not see your files. Ctrl+Enter starts the task.");
        GridDataFactory.fillDefaults().grab(true, false).hint(200, 54).applyTo(goal);
        goal.addKeyListener(KeyListener.keyPressedAdapter(event -> {
            boolean isEnter = event.keyCode == SWT.CR || event.keyCode == SWT.KEYPAD_CR;
            if (isEnter && (event.stateMask & SWT.MOD1) != 0) {
                event.doit = false;
                start();
            }
        }));

        goal.addModifyListener(event -> requestId = UUID.randomUUID().toString());

        run = new Button(parent, SWT.PUSH);
        run.setText("Run Task");
        run.addSelectionListener(SelectionListener.widgetSelectedAdapter(event -> start()));
        GridDataFactory.swtDefaults().align(SWT.FILL, SWT.BEGINNING).applyTo(run);

        Composite holder = new Composite(parent, SWT.NONE);
        GridDataFactory.fillDefaults().grab(true, true).span(2, 1).applyTo(holder);
        TableColumnLayout columns = new TableColumnLayout();
        holder.setLayout(columns);
        table = new TableViewer(holder, SWT.SINGLE | SWT.FULL_SELECTION | SWT.BORDER);
        table.getTable().setHeaderVisible(true);
        addColumn(columns, "Task", 75, Entry::title);
        addColumn(columns, "State", 25, Entry::label);
        table.setContentProvider(ArrayContentProvider.getInstance());
        table.addDoubleClickListener(event -> openResult());
        addMenu();

        Activator.get().tasks().listen(this);
        table.setInput(Activator.get().tasks().all());
    }

    private void addColumn(TableColumnLayout columns, String title, int weight, Function<Entry, String> text) {
        TableViewerColumn column = new TableViewerColumn(table, SWT.NONE);
        column.getColumn().setText(title);
        column.setLabelProvider(ColumnLabelProvider.createTextProvider(entry -> text.apply((Entry) entry)));
        columns.setColumnData(column.getColumn(), new ColumnWeightData(weight));
    }

    private void addMenu() {
        MenuManager menu = new MenuManager();
        menu.setRemoveAllWhenShown(true);
        menu.addMenuListener(manager -> {
            if (selected() == null) return;
            manager.add(action("Open Result", this::openResult));
            manager.add(action("Open in Automatio", () -> Program.launch(Documents.chatUrl(selected().jobId()))));
            manager.add(action("Remove from This List", () -> Activator.get().tasks().forget(selected())));
        });
        table.getTable().setMenu(menu.createContextMenu(table.getTable()));
    }

    private static Action action(String text, Runnable work) {
        return new Action(text) {
            @Override
            public void run() {
                work.run();
            }
        };
    }

    private Entry selected() {
        IStructuredSelection selection = table.getStructuredSelection();
        return (Entry) selection.getFirstElement();
    }

    private void start() {
        String typed = goal.getText().strip();
        if (typed.isEmpty() || !run.isEnabled()) return;
        run.setEnabled(false);
        Screen.startTask(typed, Documents.title(typed), requestId, () -> {
            if (!goal.isDisposed()) goal.setText("");
        });
        run.getDisplay().timerExec(1_500, () -> {
            if (!run.isDisposed()) run.setEnabled(true);
        });
    }

    private void openResult() {
        Entry entry = selected();
        if (entry == null) return;
        Screen.inBackground("Opening the result", () -> Activator.get().api().getTask(entry.jobId()),
            task -> Screen.openMarkdown(entry.title(), Documents.result(task)));
    }

    @Override
    public void tasksChanged() {
        Screen.onScreen(() -> {
            if (!table.getTable().isDisposed()) table.setInput(Activator.get().tasks().all());
        });
    }

    @Override
    public void taskEnded(Entry task) {
        Screen.onScreen(() -> NotificationPopup.forShell(getSite().getShell()).title("Automatio: " + task.label(), true).text(task.title()).open());
    }

    @Override
    public void setFocus() {
        goal.setFocus();
    }

    @Override
    public void dispose() {
        Activator activator = Activator.get();
        if (activator != null) activator.tasks().unlisten(this);
        super.dispose();
    }
}
