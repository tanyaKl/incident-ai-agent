
# Incident AI Agent (SRE Assistant)
AI-powered tool built with **Java 17**, **Spring Boot 3.2.5**, and **LangChain4j**.

## 🚀 Quick Start (Minimal Steps)

1. **Set API Key**: Obtain a key from [Google AI Studio](https://google.com) and set it as an environment variable:
   ```bash
   export GEMINI_API_KEY='your_api_key_here'

2. Run Application: Execute the following command from the root directory. We use the IPv4 stack flag for stable connectivity with Google services:
bash
`./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Djava.net.preferIPv4Stack=true"`


3. Access API: Open your browser at http://localhost:8080/swagger-ui.html

## 🧠 High-Level Agent Architecture
The agent is designed as a Resilient State Machine that moves through three distinct stages:

1. Extraction Stage: The agent first distills raw, often noisy user input into a concise list of technical facts. This step minimizes "token noise" and focuses the model on relevant data.
2. Generation Stage: The agent combines the extracted facts with System Knowledge (provided via application.yml) to generate a structured JSON report.
3. Self-Correction Loop: If the LLM output fails schema validation or is malformed, the orchestrator automatically triggers a Retry (up to 3 times) with a specific Recovery Prompt containing the error details, allowing the agent to fix its own response.

## 🧪 Testing Scenarios
I tested the agent's behavior using the following incident scenarios:

### 1. Database Performance Issue
*   **Input**: "Clients are getting 504 errors on the checkout page since 14:00 UTC. Database CPU is at 95%"
*   **Observed Result**:
    - **Category**: "Performance Degradation"
    - **Severity**: "high"
    - **Summary**: Should correlate 504 errors with the 95% CPU spike in the Payment Service's PostgreSQL.
    - **Hypotheses**: Focused on inefficient queries, traffic spikes, and database locking issues.
      
{
      "category": "Performance Degradation",
      "summary": "Users are experiencing HTTP 504 Gateway Timeout errors on the checkout page starting at 14:00 UTC, preventing them from completing purchases. This is directly correlated with the Payment Service's PostgreSQL database CPU utilization spiking to 95%.",
      "severity": "high",
      "hypotheses": [
      {
      "title": "Inefficient Database Queries or Recent Code Deployment",
      "reasoning": "High database CPU utilization often indicates that the database is spending excessive time processing queries...",
      "steps": [
      "Analyze PostgreSQL slow query logs for the incident period to identify specific queries consuming high CPU.",
      "Review recent code deployments...",
      "Examine `pg_stat_activity`..."
      ]
      }
      ]
      }

### 2. Resource Exhaustion (Disk Space)
*   **Input**: "Several users reported they cannot upload profile pictures. The Storage Service logs show 'No space left on device' for the /var/data/uploads partition. Other operations in the app are working fine."
*   **Target Logic**: Verify if the agent suggests infrastructure-level diagnostic steps (disk space, quotas, cleanup).
*   **Observed Result**:
    - **Category**: "storage"
    - **Severity**: "medium" (correctly identified as partial impact)
    - **Hypotheses**: Focused on partition exhaustion, stale temporary files, and insufficient quotas.
    - **Diagnostic Steps**: Includes technical actions like checking quotas and verifying cleanup cron jobs.

{
"category": "storage",
"summary": "Users are unable to upload profile pictures due to the storage partition `/var/data/uploads` being full, as indicated by 'No space left on device' errors in the Storage Service logs. This issue specifically impacts profile picture functionality, while other application operations remain unaffected.",
"severity": "medium",
"hypotheses": [
{
"title": "Unexpectedly large file uploads or excessive number of files",
"reasoning": "The partition may have filled up due to a sudden increase in the size or quantity of uploaded profile pictures, exceeding the allocated space.",
"steps": [
"Analyze the size and number of files in `/var/data/uploads` to identify any anomalies.",
"Review recent upload logs for unusually large files or a spike in upload activity.",
"Check for any potential bugs in image compression or resizing that could lead to larger files."
]
}....

### 3. Cascading Failure (Dependency Analysis)
*   **Input**: "Starting from 15:00 UTC, the Payment Service is reporting '503 Service Unavailable' errors. Auth Service logs show connection pool exhaustion. API Gateway is rejecting 40% of traffic."
*   **Target Logic**: Ability to distinguish between a "symptom" (Payment error) and the "root cause" (Auth Service).
*   **Observed Result**:
    - **Category**: "service_unavailability"
    - **Severity**: "high" (correctly identified as partial impact)
    - **Outcome**: Correctly identified Auth Service as the root cause. Suggested analyzing connection pool metrics (wait times, active/idle connections). 
      {
      "category": "service_unavailability",
      "summary": "Payment Service experienced '503 Service Unavailable' errors starting at 15:00 UTC due to Auth Service connection pool exhaustion. This resulted in the API Gateway rejecting 40% of customer traffic.",
      "severity": "high",
      "hypotheses": [
      {
      "title": "Auth Service Connection Pool Exhaustion",
      "reasoning": "The incident report explicitly states Auth Service connection pool exhaustion as the root cause. This would directly lead to failures in downstream services like Payment Service.",
      "steps": [
      "Analyze Auth Service connection pool metrics (e.g., active connections, idle connections, wait times) around the incident start time.",
      "Review Auth Service logs for any specific errors or patterns related to connection acquisition or release.",
      "Investigate recent changes or increased load on the Auth Service that might have triggered the exhaustion."
      ]
      }...

### 4. Deployment Regression (Change Analysis)
*   **Input**: "We just deployed a new version of the Billing Service at 11:00 AM. Immediately after, we started seeing 'Invalid Currency Format' exceptions in the logs. No other services were changed. Rollback is being considered."
*   **Target Logic**: Evaluate if the agent can correlate a specific event (deployment) with a sudden spike in errors and identify it as the root cause.
*   **Observed Result**:
    - **Category**: `deployment_issue`
    - **Severity**: `high` (correctly identified due to billing/financial impact)
    - **Outcome**: The agent successfully linked the deployment timestamp to the error onset. It suggested a code review of recent changes and environment configuration audits.
    - **Diagnostic Steps**: Focused on diffing code changes, verifying locale/environment settings, and testing against upstream data source formats
{   "category": "deployment_issue",
    "summary": "A new version deployment of the Billing Service at 11:00 AM resulted in 'Invalid Currency Format' exceptions immediately after deployment, impacting billing operations.",
    "severity": "high",
    "hypotheses": [
      {
       "title": "New deployment introduced a bug in currency formatting logic.",
       "reasoning": "The 'Invalid Currency Format' exceptions started immediately after the new version deployment, and no other services were changed, strongly suggesting the issue is within the deployed code.",
       "steps": [
         "Review the code changes in the latest Billing Service deployment for any modifications to currency handling or formatting.",
         "Examine the specific input data causing the 'Invalid Currency Format' exceptions to identify patterns or missing values.",
         "Test the new deployment with a staging environment using known valid currency data to reproduce the error."
       ]
     },...   

## 5. API Resilience & Recovery (503 Service Unavailable)
*   **Scenario**: Simulating high demand or temporary instability of the Google Gemini API.
*   **Input**: Any valid incident description (e.g., "Storage full").
*   **Observed Behavior**:
    - The API returns a `503 Service Unavailable` error due to high demand.
    - The Orchestrator's **State Machine** catches the error via the `isRetriable` check.
    - The system performs a retry with a slight delay (backoff).
*    **Expected Result**: Successful analysis completion after the Google service stabilizes, demonstrating that the agent doesn't crash on transient network errors.


------------------------------
## 🛠 Tech Stack

* Java 17 & Spring Boot 3.2.5
* LangChain4j 0.35.0 (Gemini 1.5 Flash)
* Jakarta Validation for schema integrity
* OpenAPI 3 (Swagger) for documentation

## ⚖️ Trade-offs & Future Improvements

### What was simplified:
* **Context Storage**: I used a simple YAML-based "Knowledge Base." In a production-grade system, this would be replaced by a **RAG (Retrieval-Augmented Generation)** architecture with a Vector Database (like Chroma or Pinecone) to handle thousands of service documents.
* **Authentication**: The API is currently open. In a real-world scenario, it would be secured with **Spring Security (OAuth2/JWT)** to prevent unauthorized access to internal diagnostic tools.
* **Local Caching**: Currently, every request goes to the LLM. I would normally implement **Redis caching** for similar incident descriptions to save costs and reduce latency.
* **Error Masking**: Internal LLM failures and stack traces are logged on the server but masked with a generic `default-message` in the API response to ensure security and prevent system internal leakage.

### What I would do differently with more time:
* **Production Observability**: I would implement **Spring Boot Actuator** to provide production-ready features such as health checks, audit logs, and detailed HTTP metrics.
* **Monitoring & Logging**: I would enhance the logging strategy by integrating **OpenTelemetry** or **ELK Stack** and adding custom **Micrometer** metrics to track token usage, response times, and "cost per incident."
* **Advanced Error Handling**: I would implement more granular exception handling to cover specific edge cases (e.g., partial JSON responses, specific API sub-errors) and provide even more resilient recovery strategies.
* **Comprehensive Testing Coverage**: While core logic is tested, I would increase coverage with more **Integration Tests** (using Testcontainers) and **Contract Tests** to ensure stability across service boundaries.
* **Asynchronous Processing**: For complex incidents, I would switch to an **Async/Reactive** approach using **Spring WebFlux** and **Server-Sent Events (SSE)** to stream the agent's reasoning process in real-time.
* **Fine-tuning Evaluation**: I would implement an **"LLM-as-a-Judge"** suite to score the quality of agent hypotheses against a set of "golden" SRE responses.
