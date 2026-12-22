package com.example.data.github

import android.util.Base64
import com.example.data.builder.AndroidProjectExporter
import com.example.data.model.AppProject
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class GitHubRepoResponse(
    val name: String = "",
    val full_name: String = "",
    val description: String? = null,
    val default_branch: String = "main",
    val html_url: String = ""
)

data class GitHubCreateRepoRequest(
    val name: String,
    val description: String = "Created with NG AppBuilder",
    val `private`: Boolean = false,
    val auto_init: Boolean = true
)

data class GitHubCommitRef(
    val sha: String = ""
)

data class GitHubBranchResponse(
    val name: String = "",
    val commit: GitHubCommitRef = GitHubCommitRef()
)

data class GitHubCreateRefRequest(
    val ref: String,
    val sha: String
)

data class GitHubCommitAuthor(
    val name: String = "",
    val date: String = ""
)

data class GitHubCommitInner(
    val message: String = "",
    val author: GitHubCommitAuthor = GitHubCommitAuthor()
)

data class GitHubCommitEntry(
    val sha: String = "",
    val commit: GitHubCommitInner = GitHubCommitInner()
)

data class GitHubContentResponse(
    val name: String = "",
    val path: String = "",
    val sha: String = "",
    val type: String = "",
    val content: String? = null,
    val encoding: String? = null
)

data class GitHubPutRequest(
    val message: String,
    val content: String,
    val branch: String? = null,
    val sha: String? = null
)

data class GitHubUserResponse(
    val login: String = "",
    val name: String? = null,
    val avatar_url: String? = null
)

interface GitHubApi {
    @GET("user")
    suspend fun getAuthenticatedUser(
        @Header("Authorization") authHeader: String
    ): GitHubUserResponse

    @POST("user/repos")
    suspend fun createRepo(
        @Header("Authorization") authHeader: String,
        @Body body: GitHubCreateRepoRequest
    ): GitHubRepoResponse

    @GET("repos/{owner}/{repo}")
    suspend fun getRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("Authorization") authHeader: String? = null
    ): GitHubRepoResponse

    @GET("repos/{owner}/{repo}/branches")
    suspend fun listBranches(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("Authorization") authHeader: String? = null
    ): List<GitHubBranchResponse>

    @POST("repos/{owner}/{repo}/git/refs")
    suspend fun createRef(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("Authorization") authHeader: String,
        @Body body: GitHubCreateRefRequest
    ): Any

    @GET("repos/{owner}/{repo}/commits")
    suspend fun listCommits(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("sha") branch: String,
        @Query("per_page") perPage: Int = 8,
        @Header("Authorization") authHeader: String? = null
    ): List<GitHubCommitEntry>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Query("ref") ref: String? = null,
        @Header("Authorization") authHeader: String? = null
    ): GitHubContentResponse

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putFileContent(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Header("Authorization") authHeader: String,
        @Body body: GitHubPutRequest
    )
}

data class GitHubImportResult(
    val repoFullName: String,
    val branch: String,
    val htmlCode: String?,
    val cssCode: String?,
    val jsCode: String?,
    val importedFiles: List<String>
)

data class GitHubSyncResult(
    val repoFullName: String,
    val branch: String,
    val pushedFiles: List<String>,
    val failedFiles: List<String>
)

data class GitHubCommitSummary(
    val shortSha: String,
    val message: String,
    val author: String,
    val date: String
)

class GitHubService {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "NGAppBuilder-Android")
                .build()
            chain.proceed(req)
        }
        .build()

    private val api: GitHubApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubApi::class.java)

    fun parseOwnerRepo(input: String): Pair<String, String>? {
        val cleaned = input.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0]
        val repo = parts[1]
        val validName = Regex("^[a-zA-Z0-9._-]+$")
        if (!validName.matches(owner) || !validName.matches(repo)) return null
        return owner to repo
    }

    suspend fun verifyToken(token: String): Result<GitHubUserResponse> = withContext(Dispatchers.IO) {
        try {
            val user = api.getAuthenticatedUser("Bearer ${token.trim()}")
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    suspend fun createRepository(
        token: String,
        repoName: String,
        isPrivate: Boolean
    ): Result<GitHubRepoResponse> = withContext(Dispatchers.IO) {
        try {
            val safeName = repoName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "-")
            if (safeName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid repository name."))
            }
            val created = api.createRepo(
                authHeader = "Bearer ${token.trim()}",
                body = GitHubCreateRepoRequest(
                    name = safeName,
                    `private` = isPrivate,
                    auto_init = true
                )
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    suspend fun listBranches(repoInput: String, token: String?): Result<List<String>> =
        withContext(Dispatchers.IO) {
            try {
                val (owner, repo) = parseOwnerRepo(repoInput)
                    ?: return@withContext Result.failure(IllegalArgumentException("Enter owner/repo format."))
                val auth = token?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
                val names = api.listBranches(owner, repo, auth).map { it.name }
                Result.success(names)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(Exception(friendlyError(e)))
            }
        }

    suspend fun createBranch(
        repoInput: String,
        token: String,
        baseBranch: String,
        newBranch: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val (owner, repo) = parseOwnerRepo(repoInput)
                ?: return@withContext Result.failure(IllegalArgumentException("Enter owner/repo format."))
            val safeNew = newBranch.trim().replace(Regex("[^a-zA-Z0-9._/-]"), "")
            if (safeNew.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid branch name."))
            }
            val auth = "Bearer ${token.trim()}"
            val branches = api.listBranches(owner, repo, auth)
            val base = branches.firstOrNull { it.name == baseBranch } ?: branches.firstOrNull()
                ?: return@withContext Result.failure(Exception("Base branch not found."))
            api.createRef(
                owner = owner,
                repo = repo,
                authHeader = auth,
                body = GitHubCreateRefRequest(ref = "refs/heads/$safeNew", sha = base.commit.sha)
            )
            Result.success(safeNew)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    suspend fun listCommitHistory(
        repoInput: String,
        branch: String,
        token: String?
    ): Result<List<GitHubCommitSummary>> = withContext(Dispatchers.IO) {
        try {
            val (owner, repo) = parseOwnerRepo(repoInput)
                ?: return@withContext Result.failure(IllegalArgumentException("Enter owner/repo format."))
            val auth = token?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val commits = api.listCommits(owner, repo, branch.ifBlank { "main" }, 8, auth)
            Result.success(
                commits.map { entry ->
                    GitHubCommitSummary(
                        shortSha = entry.sha.take(7),
                        message = entry.commit.message.lineSequence().firstOrNull().orEmpty(),
                        author = entry.commit.author.name,
                        date = entry.commit.author.date.take(10)
                    )
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    suspend fun importWebProject(
        repoInput: String,
        branch: String?,
        token: String?
    ): Result<GitHubImportResult> = withContext(Dispatchers.IO) {
        try {
            val (owner, repo) = parseOwnerRepo(repoInput)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Enter a valid repository like owner/repo or GitHub URL.")
                )
            val auth = token?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val meta = api.getRepo(owner, repo, auth)
            val targetBranch = branch?.takeIf { it.isNotBlank() } ?: meta.default_branch

            val htmlCandidates = listOf("index.html", "www/index.html", "app/src/main/assets/www/index.html", "public/index.html")
            val cssCandidates = listOf("styles.css", "style.css", "css/style.css", "app/src/main/assets/www/styles.css")
            val jsCandidates = listOf("app.js", "script.js", "main.js", "js/app.js", "app/src/main/assets/www/app.js")

            val imported = mutableListOf<String>()
            val htmlPair = fetchFirstExisting(owner, repo, htmlCandidates, targetBranch, auth)
            htmlPair?.let { imported += it.first }
            val cssPair = fetchFirstExisting(owner, repo, cssCandidates, targetBranch, auth)
            cssPair?.let { imported += it.first }
            val jsPair = fetchFirstExisting(owner, repo, jsCandidates, targetBranch, auth)
            jsPair?.let { imported += it.first }

            if (imported.isEmpty()) {
                return@withContext Result.failure(
                    Exception("Connected to ${meta.full_name} ($targetBranch), but no index.html / CSS / JS files were found.")
                )
            }

            Result.success(
                GitHubImportResult(
                    repoFullName = meta.full_name,
                    branch = targetBranch,
                    htmlCode = htmlPair?.second,
                    cssCode = cssPair?.second,
                    jsCode = jsPair?.second,
                    importedFiles = imported
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    suspend fun exportProjectToRepo(
        repoInput: String,
        branch: String,
        commitMessage: String,
        token: String,
        project: AppProject
    ): Result<GitHubSyncResult> = withContext(Dispatchers.IO) {
        try {
            val (owner, repo) = parseOwnerRepo(repoInput)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Enter a valid repository like owner/repo.")
                )
            if (token.isBlank()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Connect a GitHub token (Contents: Read & Write) to push files.")
                )
            }
            val auth = "Bearer ${token.trim()}"
            val meta = api.getRepo(owner, repo, auth)
            val targetBranch = branch.trim().ifBlank { meta.default_branch }
            val safeMessage = commitMessage.trim().ifBlank { "Sync ${project.name} from NG AppBuilder" }
            val files = AndroidProjectExporter.buildExportFiles(project.copy(githubBranch = targetBranch))

            val pushed = mutableListOf<String>()
            val failed = mutableListOf<String>()
            for ((path, content) in files) {
                try {
                    val existingSha = try {
                        api.getFileContent(owner, repo, path, targetBranch, auth).sha.takeIf { it.isNotBlank() }
                    } catch (_: HttpException) {
                        null
                    }
                    val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                    api.putFileContent(
                        owner = owner,
                        repo = repo,
                        path = path,
                        authHeader = auth,
                        body = GitHubPutRequest(
                            message = "$safeMessage ($path)",
                            content = encoded,
                            branch = targetBranch,
                            sha = existingSha
                        )
                    )
                    pushed += path
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    failed += path
                }
            }
            if (pushed.isEmpty()) {
                Result.failure(Exception("Could not push files to ${meta.full_name} ($targetBranch). Check token permissions."))
            } else {
                Result.success(GitHubSyncResult(meta.full_name, targetBranch, pushed, failed))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e)))
        }
    }

    private suspend fun fetchFirstExisting(
        owner: String,
        repo: String,
        candidates: List<String>,
        branch: String,
        auth: String?
    ): Pair<String, String>? {
        for (path in candidates) {
            try {
                val res = api.getFileContent(owner, repo, path, branch, auth)
                val raw = res.content ?: continue
                val clean = raw.replace("\n", "").replace("\r", "")
                val decoded = String(Base64.decode(clean, Base64.DEFAULT), Charsets.UTF_8)
                return path to decoded
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // try next candidate
            }
        }
        return null
    }

    private fun friendlyError(e: Exception): String = when (e) {
        is HttpException -> when (e.code()) {
            401 -> "GitHub rejected the token (401). Check or rotate your token."
            403 -> "GitHub access denied or rate-limited (403)."
            404 -> "Repository or branch not found (404)."
            422 -> "GitHub validation error (422): repository or branch may already exist."
            else -> "GitHub API error (${e.code()}): ${e.message()}"
        }
        else -> e.localizedMessage ?: "Network error connecting to GitHub."
    }
}
