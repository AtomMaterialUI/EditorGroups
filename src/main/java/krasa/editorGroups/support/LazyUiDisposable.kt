package krasa.editorGroups.support

import com.intellij.ide.DataManager
import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.PlatformDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.util.ui.update.UiNotifyConnector
import javax.swing.JComponent

private val LOG = Logger.getInstance("krasa.editorGroups.support.LazyUiDisposable")

/** Runs [task] once [ui] is first shown, then registers [child] (if disposable) under the best available parent. */
fun <T> lazyUiDisposable(parent: Disposable?, ui: JComponent, child: T, task: (child: T, project: Project?) -> Unit) {
  UiNotifyConnector.doWhenFirstShown(ui) {
    val context = DataManager.getInstance().getDataContext(ui)
    val project = CommonDataKeys.PROJECT.getData(context)

    val actualParent = parent
      ?: PlatformDataKeys.UI_DISPOSABLE.getData(context)
      ?: project?.also { LOG.warn("use project as a parent disposable") } // NON-NLS
      ?: ApplicationManager.getApplication().also { LOG.warn("use application as a parent disposable") } // NON-NLS

    task(child, project)
    if (child is Disposable) {
      Disposer.register(actualParent, child)
    }
  }
}
