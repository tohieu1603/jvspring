pipeline {
    agent any

    tools {
        maven 'Maven-3.9'
        jdk 'JDK-21'
    }

    environment {
        DOCKER_REGISTRY    = 'microservices'
        DOCKER_HUB_USER    = credentials('docker-hub-username')
        SONAR_HOST         = 'http://sonarqube:9000'
        K8S_NAMESPACE      = 'microservices'
        K8S_NAMESPACE_STG  = 'microservices-staging'
        SLACK_CHANNEL      = '#ci-cd'
        MAVEN_OPTS         = '-Xmx2g -XX:+TieredCompilation'
    }

    options {
        buildDiscarder(logRotator(numToKeepStr: '20'))
        timeout(time: 60, unit: 'MINUTES')
        timestamps()
        ansiColor('xterm')
        disableConcurrentBuilds(abortPrevious: true)
    }

    stages {

        // ─────────────────────────────────────────────
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.GIT_COMMIT_SHORT = sh(script: "git rev-parse --short HEAD", returnStdout: true).trim()
                    env.IMAGE_TAG        = "${env.BUILD_NUMBER}-${env.GIT_COMMIT_SHORT}"
                    echo "Building commit ${env.GIT_COMMIT_SHORT} as image tag ${env.IMAGE_TAG}"
                }
            }
        }

        // ─────────────────────────────────────────────
        stage('Build & Test') {
            parallel {
                stage('auth-service') {
                    steps {
                        sh 'mvn -pl auth-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'auth-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('catalog-service') {
                    steps {
                        sh 'mvn -pl catalog-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'catalog-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('inventory-service') {
                    steps {
                        sh 'mvn -pl inventory-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'inventory-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('cart-service') {
                    steps {
                        sh 'mvn -pl cart-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'cart-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('order-service') {
                    steps {
                        sh 'mvn -pl order-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'order-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('user-profile-service') {
                    steps {
                        sh 'mvn -pl user-profile-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'user-profile-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('payment-service') {
                    steps {
                        sh 'mvn -pl payment-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'payment-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('notification-service') {
                    steps {
                        sh 'mvn -pl notification-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'notification-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('review-service') {
                    steps {
                        sh 'mvn -pl review-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'review-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('voucher-service') {
                    steps {
                        sh 'mvn -pl voucher-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'voucher-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('shipping-service') {
                    steps {
                        sh 'mvn -pl shipping-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'shipping-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('search-service') {
                    steps {
                        sh 'mvn -pl search-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'search-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('wishlist-service') {
                    steps {
                        sh 'mvn -pl wishlist-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'wishlist-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('flash-sale-service') {
                    steps {
                        sh 'mvn -pl flash-sale-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'flash-sale-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('analytics-service') {
                    steps {
                        sh 'mvn -pl analytics-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'analytics-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('recommendation-service') {
                    steps {
                        sh 'mvn -pl recommendation-service -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'recommendation-service/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('api-gateway') {
                    steps {
                        sh 'mvn -pl api-gateway -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'api-gateway/target/surefire-reports/*.xml'
                        }
                    }
                }
                stage('eureka-server') {
                    steps {
                        sh 'mvn -pl eureka-server -am verify -T 1C -q'
                    }
                    post {
                        always {
                            junit allowEmptyResults: true,
                                  testResults: 'eureka-server/target/surefire-reports/*.xml'
                        }
                    }
                }
            }
        }

        // ─────────────────────────────────────────────
        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        mvn sonar:sonar \
                            -Dsonar.projectKey=microservices-platform \
                            -Dsonar.host.url=${SONAR_HOST} \
                            -Dsonar.coverage.jacoco.xmlReportPaths=**/target/site/jacoco/jacoco.xml \
                            -T 1C -q
                    '''
                }
            }
        }

        // ─────────────────────────────────────────────
        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        // ─────────────────────────────────────────────
        stage('Build Docker Images') {
            when {
                anyOf {
                    branch 'main'
                    branch 'develop'
                }
            }
            steps {
                script {
                    def services = [
                        'auth-service',
                        'catalog-service',
                        'inventory-service',
                        'cart-service',
                        'order-service',
                        'user-profile-service',
                        'payment-service',
                        'notification-service',
                        'review-service',
                        'voucher-service',
                        'shipping-service',
                        'search-service',
                        'wishlist-service',
                        'flash-sale-service',
                        'analytics-service',
                        'recommendation-service',
                        'api-gateway',
                        'eureka-server'
                    ]

                    def buildTasks = [:]
                    services.each { svc ->
                        def serviceName = svc   // capture for closure
                        buildTasks[serviceName] = {
                            def img = docker.build(
                                "${DOCKER_REGISTRY}/${serviceName}:${env.IMAGE_TAG}",
                                "--build-arg BUILD_VERSION=${env.IMAGE_TAG} ./${serviceName}"
                            )
                            // also tag as 'latest' for the active branch
                            img.tag('latest')
                        }
                    }
                    parallel buildTasks
                }
            }
        }

        // ─────────────────────────────────────────────
        stage('Push Docker Images') {
            when {
                anyOf {
                    branch 'main'
                    branch 'develop'
                }
            }
            steps {
                script {
                    def services = [
                        'auth-service',
                        'catalog-service',
                        'inventory-service',
                        'cart-service',
                        'order-service',
                        'user-profile-service',
                        'payment-service',
                        'notification-service',
                        'review-service',
                        'voucher-service',
                        'shipping-service',
                        'search-service',
                        'wishlist-service',
                        'flash-sale-service',
                        'analytics-service',
                        'recommendation-service',
                        'api-gateway',
                        'eureka-server'
                    ]

                    withCredentials([usernamePassword(
                        credentialsId: 'docker-hub',
                        usernameVariable: 'DOCKER_USER',
                        passwordVariable: 'DOCKER_PASS'
                    )]) {
                        sh 'echo "$DOCKER_PASS" | docker login -u "$DOCKER_USER" --password-stdin'

                        def pushTasks = [:]
                        services.each { svc ->
                            def serviceName = svc
                            pushTasks[serviceName] = {
                                sh "docker push ${DOCKER_REGISTRY}/${serviceName}:${env.IMAGE_TAG}"
                                sh "docker push ${DOCKER_REGISTRY}/${serviceName}:latest"
                            }
                        }
                        parallel pushTasks

                        sh 'docker logout'
                    }
                }
            }
        }

        // ─────────────────────────────────────────────
        stage('Deploy to Kubernetes') {
            stages {

                stage('Deploy – Staging') {
                    when { branch 'develop' }
                    steps {
                        withCredentials([file(credentialsId: 'kubeconfig-staging', variable: 'KUBECONFIG')]) {
                            sh '''
                                kubectl apply -f k8s/namespace.yml
                                kubectl apply -f k8s/config/   -n ${K8S_NAMESPACE_STG}
                                kubectl apply -f k8s/infra/    -n ${K8S_NAMESPACE_STG}
                                kubectl apply -f k8s/services/ -n ${K8S_NAMESPACE_STG}

                                # Update image tags for each service
                                for svc in auth-service catalog-service inventory-service cart-service \
                                           order-service user-profile-service payment-service notification-service \
                                           review-service voucher-service shipping-service search-service \
                                           wishlist-service flash-sale-service analytics-service recommendation-service \
                                           api-gateway eureka-server; do
                                    kubectl set image deployment/${svc} \
                                        ${svc}=${DOCKER_REGISTRY}/${svc}:${IMAGE_TAG} \
                                        -n ${K8S_NAMESPACE_STG} --record
                                done

                                kubectl rollout status deployment --timeout=5m -n ${K8S_NAMESPACE_STG}
                            '''
                        }
                    }
                }

                stage('Deploy – Production') {
                    when { branch 'main' }
                    input {
                        message 'Deploy to PRODUCTION?'
                        ok 'Yes, deploy'
                        submitter 'admin,release-manager'
                        parameters {
                            string(
                                name: 'DEPLOY_NOTE',
                                defaultValue: '',
                                description: 'Optional release note'
                            )
                        }
                    }
                    steps {
                        withCredentials([file(credentialsId: 'kubeconfig-production', variable: 'KUBECONFIG')]) {
                            sh '''
                                kubectl apply -f k8s/namespace.yml
                                kubectl apply -f k8s/config/   -n ${K8S_NAMESPACE}
                                kubectl apply -f k8s/infra/    -n ${K8S_NAMESPACE}
                                kubectl apply -f k8s/services/ -n ${K8S_NAMESPACE}

                                for svc in auth-service catalog-service inventory-service cart-service \
                                           order-service user-profile-service payment-service notification-service \
                                           review-service voucher-service shipping-service search-service \
                                           wishlist-service flash-sale-service analytics-service recommendation-service \
                                           api-gateway eureka-server; do
                                    kubectl set image deployment/${svc} \
                                        ${svc}=${DOCKER_REGISTRY}/${svc}:${IMAGE_TAG} \
                                        -n ${K8S_NAMESPACE} --record
                                done

                                kubectl rollout status deployment --timeout=10m -n ${K8S_NAMESPACE}
                            '''
                        }
                    }
                }
            }
        }

    } // end stages

    // ─────────────────────────────────────────────────
    post {

        always {
            junit allowEmptyResults: true,
                  testResults: '**/target/surefire-reports/*.xml'

            jacoco(
                execPattern:         '**/target/jacoco.exec',
                classPattern:        '**/target/classes',
                sourcePattern:       '**/src/main/java',
                exclusionPattern:    '**/*Test*.class',
                changeBuildStatus:   false,
                minimumLineCoverage: '60'
            )

            cleanWs(cleanWhenAborted: true,
                    cleanWhenFailure: true,
                    cleanWhenSuccess: true,
                    deleteDirs:       true)
        }

        success {
            slackSend(
                channel: env.SLACK_CHANNEL,
                color:   'good',
                message: ":white_check_mark: *${env.JOB_NAME}* #${env.BUILD_NUMBER} succeeded " +
                         "on `${env.BRANCH_NAME}` — <${env.BUILD_URL}|Open>"
            )
        }

        failure {
            slackSend(
                channel: env.SLACK_CHANNEL,
                color:   'danger',
                message: ":x: *${env.JOB_NAME}* #${env.BUILD_NUMBER} *FAILED* " +
                         "on `${env.BRANCH_NAME}` — <${env.BUILD_URL}|Open>"
            )
            emailext(
                subject: "FAILED: ${env.JOB_NAME} #${env.BUILD_NUMBER}",
                body:    "Build URL: ${env.BUILD_URL}\nBranch: ${env.BRANCH_NAME}",
                to:      'devops-team@company.com'
            )
        }

        unstable {
            slackSend(
                channel: env.SLACK_CHANNEL,
                color:   'warning',
                message: ":warning: *${env.JOB_NAME}* #${env.BUILD_NUMBER} is UNSTABLE " +
                         "on `${env.BRANCH_NAME}` — <${env.BUILD_URL}|Open>"
            )
        }

    }
}
