package krasa.editorGroups.index

import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.util.indexing.FileBasedIndex
import com.intellij.util.indexing.FileBasedIndex.ValueProcessor

@Service(Service.Level.APP)
class FileNameIndexService {
  /**
   * Retrieves the virtual files whose name without extension matches [name] within [scope].
   *
   * The index keys are lowercase, so the lookup is a single exact key access; case-sensitive matching is applied afterwards.
   */
  fun getVirtualFilesByName(name: String, caseSensitively: Boolean, scope: GlobalSearchScope): MutableCollection<VirtualFile> {
    val files = getVirtualFilesByName(name, scope)
    if (!caseSensitively) return files

    files.removeIf { FileUtil.getNameWithoutExtension(it.name) != name }
    return files
  }

  private fun getVirtualFilesByName(name: String, scope: GlobalSearchScope): MutableSet<VirtualFile> {
    val files: MutableSet<VirtualFile> = mutableSetOf()
    FileBasedIndex.getInstance().processValues(
      FilenameWithoutExtensionIndex.NAME,
      name.lowercase(),
      null,
      ValueProcessor { file: VirtualFile, _: Void? ->
        files.add(file)
        true
      },
      scope,
      null
    )
    return files
  }

  companion object {
    @JvmStatic
    val instance: FileNameIndexService
      get() = service()
  }
}
