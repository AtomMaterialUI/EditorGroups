package krasa.editorGroups.support

import com.intellij.filename.UniqueNameBuilder
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vfs.VirtualFile
import krasa.editorGroups.model.Link
import krasa.editorGroups.model.VirtualFileLink

/** Data Structure to handle a list of files, with possible duplicates. */
class UniqueTabNameBuilder(private val project: Project) {
  private val root: String = project.basePath?.let(FileUtil::toSystemIndependentName).orEmpty()

  fun getNamesByPath(paths: List<Link>, currentFile: VirtualFile?): MutableMap<Link, String> {
    val uniqueNameBuilder = UniqueNameBuilder<Link>(root, "/")
    val pathToName: MutableMap<Link, String> = HashMap()
    val nameToPath: MutableMap<String, Link> = HashMap()
    val pathsWithDuplicateName: MutableSet<Link> = HashSet()

    // Add all links to the maps
    paths.forEach { link ->
      put(
        pathToName = pathToName,
        nameToPath = nameToPath,
        pathsWithDuplicateName = pathsWithDuplicateName,
        link = link
      )
    }

    // Add current file if not already
    if (currentFile != null) {
      val currentFilePath = currentFile.path
      val containsCurrentFile = pathToName.keys.any { it.path == currentFilePath }

      if (!containsCurrentFile) {
        put(
          pathToName = pathToName,
          nameToPath = nameToPath,
          pathsWithDuplicateName = pathsWithDuplicateName,
          link = VirtualFileLink(currentFile, project)
        )
      }
    }

    for (link in pathsWithDuplicateName) {
      // For duplicates, add the path
      uniqueNameBuilder.addPath(link, link.path)

      // Replace the entry with the non duplicated entry
      pathToName[link] = uniqueNameBuilder.getShortPath(link)
    }
    return pathToName
  }

  private fun put(
    pathToName: MutableMap<Link, String>,
    nameToPath: MutableMap<String, Link>,
    pathsWithDuplicateName: MutableSet<Link>,
    link: Link
  ) {
    val name = link.name

    val duplicatePath = nameToPath[name]
    if (duplicatePath != null) {
      pathsWithDuplicateName.add(duplicatePath)
      pathsWithDuplicateName.add(link)
    }

    pathToName[link] = name
    nameToPath[name] = link
  }
}
