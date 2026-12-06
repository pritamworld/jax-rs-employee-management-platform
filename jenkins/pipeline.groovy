// Shared scripted pipeline used by jenkins/Jenkinsfile and pipelines/*/Jenkinsfile.
def run(String targetEnv) {
    if (!(targetEnv in ['dev', 'qa', 'prod'])) {
        error("Unsupported TARGET_ENV '${targetEnv}'. Choose dev, qa or prod.")
    }
    if (targetEnv == 'prod' && env.BRANCH_NAME != 'main' && env.BRANCH_NAME != null) {
        error('Production deployment is allowed only from main.')
    }

    def appName = 'employee-management'
    def registry = env.DOCKER_REGISTRY ?: 'ghcr.io'
    def imageName = "${registry}/${env.GITHUB_OWNER ?: 'replace-org'}/${appName}"
    def imageTag = "${env.BUILD_NUMBER}-${env.GIT_COMMIT?.take(7) ?: 'local'}"
    def deployCredential = [dev: 'azure-vm-dev-ssh', qa: 'azure-vm-qa-ssh', prod: 'azure-vm-prod-ssh'][targetEnv]
    def vmHostCredential = [dev: 'azure-vm-dev-host', qa: 'azure-vm-qa-host', prod: 'azure-vm-prod-host'][targetEnv]
    def vmUserCredential = [dev: 'azure-vm-dev-user', qa: 'azure-vm-qa-user', prod: 'azure-vm-prod-user'][targetEnv]

    try {
        stage('Checkout') {
            checkout scm
            sh 'git status --short'
        }
        stage('Build') {
            sh 'chmod +x scripts/*.sh'
            sh 'scripts/build.sh'
            archiveArtifacts artifacts: 'target/employee-management.war', fingerprint: true
        }
        stage('Unit & Integration Tests') {
            sh 'scripts/test.sh'
            junit allowEmptyResults: false, testResults: 'target/surefire-reports/*.xml'
        }
        stage('Security Scan') {
            sh 'scripts/security-scan.sh'
            archiveArtifacts artifacts: 'target/dependency-check-report.html', allowEmptyArchive: true
        }
        stage('Docker Build & Image Scan') {
            sh "scripts/docker-build.sh '${imageName}' '${imageTag}'"
            withEnv(["IMAGE_NAME=${imageName}", "IMAGE_TAG=${imageTag}"]) {
                sh 'scripts/container-scan.sh'
            }
            // Push is performed only when registry credentials are configured.
            withCredentials([usernamePassword(credentialsId: 'container-registry-credentials', usernameVariable: 'REGISTRY_USER', passwordVariable: 'REGISTRY_PASSWORD')]) {
                sh '''#!/usr/bin/env bash
                    set -euo pipefail
                    echo "$REGISTRY_PASSWORD" | docker login "$DOCKER_REGISTRY" -u "$REGISTRY_USER" --password-stdin
                    docker push "$IMAGE_NAME:$IMAGE_TAG"
                    docker logout "$DOCKER_REGISTRY"
                '''.replace('$DOCKER_REGISTRY', registry).replace('$IMAGE_NAME', imageName).replace('$IMAGE_TAG', imageTag)
            }
        }
        if (targetEnv == 'prod') {
            stage('Production Approval') {
                timeout(time: 30, unit: 'MINUTES') {
                    input message: "Deploy ${appName}:${imageTag} to PRODUCTION?", ok: 'Approve production deployment'
                }
            }
        }
        stage("Deploy ${targetEnv.toUpperCase()}") {
            withCredentials([
                sshUserPrivateKey(credentialsId: deployCredential, keyFileVariable: 'SSH_KEY', usernameVariable: 'SSH_USER'),
                string(credentialsId: vmHostCredential, variable: 'VM_HOST'),
                string(credentialsId: vmUserCredential, variable: 'VM_USER')
            ]) {
                sh "scripts/deploy.sh '${targetEnv}' '${imageName}' '${imageTag}'"
            }
        }
        stage('Smoke Test') {
            withCredentials([string(credentialsId: "${targetEnv}-health-url", variable: 'HEALTH_URL')]) {
                sh 'scripts/health-check.sh "$HEALTH_URL"'
            }
        }
        currentBuild.result = 'SUCCESS'
    } catch (err) {
        currentBuild.result = 'FAILURE'
        throw err
    } finally {
        sh 'docker image prune -f || true'
        cleanWs deleteDirs: true, notFailBuild: true
    }
}
return this
