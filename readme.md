# GitHub Workflow CLI
A command-line tool that monitors GitHub Actions workflow runs in real-time, reporting workflow, job and step events as
they happen.

After monitoring a repository, a corresponding `.json` file is created to keep on the disk the last moment monitored.

By restarting the tool on a repository previously monitored, the missing historic will be restored. 

## Installation
You can either download the pinned `jar` file or build your own by cloning the project and launching the build task:
```bash
   ./gradlew build
   ```
The `jar` file will be located in `build/libs/GithubWorkflowCLI-1.0.jar`.

## How to use

To use this tool, you'll need:
- the URL of the repository you want to monitor
- a valid GitHub token of your account

You can also specify the timing interval between two polls, by default the interval is set to 10 seconds.

### Usage:

```bash
java -jar GithubWorkflowCLI-1.0.jar <repositoryURL> <token> [pollInterval=10]
```

### Example:
```bash
java -jar GithubWorkflowCLI-1.0.jar https://github.com/microsoft/vscode ghp_1234567890987654321 5
```