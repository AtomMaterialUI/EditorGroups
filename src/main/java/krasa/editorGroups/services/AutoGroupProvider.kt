package krasa.editorGroups.services

import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.project.IndexNotReadyException
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectCoreUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.testFramework.LightVirtualFile
import krasa.editorGroups.index.FileNameIndexService
import krasa.editorGroups.model.*
import krasa.editorGroups.settings.EditorGroupsSettings
import krasa.editorGroups.support.Notifications.notifyTooManyFiles
import krasa.editorGroups.support.RegexFileResolver
import krasa.editorGroups.support.getNameWithoutTypeAndExt
import krasa.editorGroups.support.isJarOrZip

@Service(Service.Level.PROJECT)
class AutoGroupProvider(private val project: Project) {
  /**
   * Returns the "Same Folder" group
   *
   * @param file the [VirtualFile] for which the folder group is to be created
   * @return an [EditorGroup] representing the group of files in the same folder as the given file
   */
  fun getFolderGroup(file: VirtualFile): EditorGroup {
    val parent = file.parent

    val regexGroup = RegexGroup(
      RegexGroupModel.from(),
      parent
    )

    val links: List<Link> = RegexFileResolver(project).resolveRegexGroupLinks(regexGroup, file)
    return FolderGroup(folder = parent, links = links, project = project)
  }

  /**
   * Retrieves a group of files that have the same name as the given file.
   *
   * @param currentFile The file for which the same-name group is being retrieved.
   * @return An instance of [EditorGroup] containing the files with the same name.
   */
  fun getSameNameGroup(currentFile: VirtualFile): EditorGroup {
    val nameWithoutExtension = currentFile.nameWithoutExtension

    val links = collectFilesByName(nameWithoutExtension, currentFile)
    return SameNameGroup(
      fileNameWithoutExtension = nameWithoutExtension,
      links = Link.fromVirtualFiles(links, project),
      project = project
    )
  }

  /**
   * Retrieves a group of files that have the same feature as the given file.
   *
   * @param currentFile The file for which the same-feature group is being retrieved.
   * @return An instance of [EditorGroup] containing the files with the same feature.
   */
  fun getSameFeatureGroup(currentFile: VirtualFile): EditorGroup {
    val nameWithoutExtension = getNameWithoutTypeAndExt(currentFile.name).toString()

    val links = collectFilesByName(nameWithoutExtension, currentFile)
    return SameFeatureGroup(
      fileNameWithoutExtension = nameWithoutExtension,
      links = Link.fromVirtualFiles(links, project),
      project = project
    )
  }

  /**
   * Collects the project files named [name] (up to the group size limit), always including [currentFile].
   *
   * While indexing, returns an invalid placeholder file instead.
   */
  private fun collectFilesByName(name: String, currentFile: VirtualFile): List<VirtualFile> {
    val start = System.currentTimeMillis()
    val paths = mutableListOf<VirtualFile>()

    try {
      val filesByName = FileNameIndexService.instance.getVirtualFilesByName(
        name,
        true,
        GlobalSearchScope.projectScope(project)
      )
      LOG.debug { "<getVirtualFilesByName=$filesByName" } // NON-NLS

      val groupSizeLimit = EditorGroupsSettings.instance.groupSizeLimit

      // The current file always counts towards the limit
      paths.add(currentFile)

      // collect all files, within the limit
      for (file in filesByName) {
        if (file == currentFile || shouldSkipFile(file)) continue

        if (paths.size >= groupSizeLimit) {
          notifyTooManyFiles()
          LOG.warn("<collectFilesByName: too many results for $name = ${filesByName.size}") // NON-NLS
          break
        }

        paths.add(file)
      }
    } catch (e: ProcessCanceledException) {
      throw e
    } catch (e: Exception) {
      // Dumb mode is an expected state, not an error
      if (e !is IndexNotReadyException) LOG.error(e)

      val vf = LightVirtualFile(INDEXING)
      vf.isValid = false

      paths.clear()
      paths.add(vf)
    }

    val duration = System.currentTimeMillis() - start
    if (duration > DURATION) {
      LOG.warn("collectFilesByName took ${duration}ms for '$name', results: ${paths.size}")
    } // NON-NLS

    LOG.debug { "collectFilesByName ${duration}ms for '$name', results: ${paths.size}" } // NON-NLS

    return paths
  }

  private fun shouldSkipFile(virtualFile: VirtualFile): Boolean = when {
    ProjectCoreUtil.isProjectOrWorkspaceFile(virtualFile) -> true
    isJarOrZip(virtualFile)                               -> true
    virtualFile.isDirectory                               -> true
    else                                                  -> false
  }

  companion object {
    private val LOG = logger<AutoGroupProvider>()

    const val INDEXING: String = "Indexing..."
    const val DURATION: Long = 500

    fun getInstance(project: Project): AutoGroupProvider = project.getService(AutoGroupProvider::class.java)
  }
}
