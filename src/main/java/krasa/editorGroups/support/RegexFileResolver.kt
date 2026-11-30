package krasa.editorGroups.support

import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectFileIndex
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileVisitor
import krasa.editorGroups.model.Link
import krasa.editorGroups.model.RegexGroup
import krasa.editorGroups.model.RegexGroupModel
import krasa.editorGroups.model.Scope
import krasa.editorGroups.settings.EditorGroupsSettings
import java.util.regex.Matcher
import kotlin.time.TimeSource

class RegexFileResolver(private val project: Project) {
  private val links: MutableSet<VirtualFile> = HashSet()
  private val log = thisLogger()

  fun resolveRegexGroupLinks(regexGroup: RegexGroup, currentFile: VirtualFile?): List<Link> {
    log.debug { "<resolveRegexGroupLinks" } // NON-NLS

    val start = TimeSource.Monotonic.markNow()
    val regexGroupModel = regexGroup.regexGroupModel
    val referenceMatcher = regexGroup.referenceMatcher

    if (currentFile != null) {
      // always include it in case there are too many matches
      links.add(currentFile)
    }

    val pattern = regexGroupModel.regexPattern ?: return Link.fromVirtualFiles(links, project)
    val groupMatcher = pattern.matcher("")
    val projectFileIndex = ProjectFileIndex.getInstance(project)
    val folders = regexGroup.getScopes(project)

    try {
      folders
        .asSequence()
        .filterNotNull()
        .forEach {
          processFolders(
            regexGroup = regexGroup,
            regexGroupModel = regexGroupModel,
            referenceMatcher = referenceMatcher,
            groupMatcher = groupMatcher,
            projectFileIndex = projectFileIndex,
            folder = it
          )
        }
    } catch (e: TooManyFilesException) {
      e.showNotification()
      log.warn("Found too many matching files, skipping. Size=${links.size} $regexGroup") // NON-NLS
      log.debug { links.toString() }
    }

    val duration = start.elapsedNow().inWholeMilliseconds
    if (duration > DURATION) log.warn("<resolveRegexGroup ${duration}ms $regexGroup; links=$links") // NON-NLS

    log.debug { "<resolveRegexGroup ${duration}ms links=$links" } // NON-NLS

    return Link.fromVirtualFiles(links, project)
  }

  private fun processFolders(
    regexGroup: RegexGroup,
    regexGroupModel: RegexGroupModel,
    referenceMatcher: Matcher?,
    groupMatcher: Matcher,
    projectFileIndex: ProjectFileIndex,
    folder: VirtualFile
  ) {
    VfsUtilCore.visitChildrenRecursively(
      folder,
      object : VirtualFileVisitor<Any?>() {
        override fun visitFileEx(child: VirtualFile): Result {
          when {
            child.isDirectory -> {
              ProgressManager.checkCanceled()

              if (shouldSkipDirectory(
                  child = child,
                  regexGroupModel = regexGroupModel,
                  regexGroup = regexGroup,
                  projectFileIndex = projectFileIndex
                )
              ) {
                return SKIP_CHILDREN
              }
            }

            else              -> {
              val matcher = groupMatcher.reset(child.name)
              if (matches(regexGroupModel, referenceMatcher, matcher)) {
                links.add(child)

                if (links.size > EditorGroupsSettings.instance.groupSizeLimit) throw TooManyFilesException()
              }
            }
          }
          return CONTINUE
        }
      }
    )
  }

  private fun shouldSkipDirectory(
    child: VirtualFile,
    regexGroupModel: RegexGroupModel,
    regexGroup: RegexGroup,
    projectFileIndex: ProjectFileIndex
  ): Boolean = when (regexGroupModel.myScope) {
    Scope.CURRENT_FOLDER -> child != regexGroup.folder
    else                 -> projectFileIndex.isExcluded(child)
  }

  private fun matches(regexGroupModel: RegexGroupModel, referenceMatcher: Matcher?, matcher: Matcher): Boolean {
    if (!matcher.matches()) return false

    if (referenceMatcher == null) return true

    val minGroups = minOf(referenceMatcher.groupCount(), matcher.groupCount())
    return (1..minGroups).all { index ->
      when {
        regexGroupModel.isComparingGroup(index) -> referenceMatcher.group(index) == matcher.group(index)
        else                                    -> true
      }
    }
  }

  companion object {
    const val DURATION: Int = 500
  }
}