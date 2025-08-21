# Real-Time Fraud Detection System

### A cloud-native, rule-based fraud detection service running on GKE. 

--- 

## 📌 Table of Contents
- [Architecture Overview](#overview)
- [Deploy to GCP](#deployment)
- [Testing](#testing)
- [Inside the Architecture](#inside)
- [Future Work](#future)


## Architecture Overview
<a id="architecture-overview"></a> 

### 1. System Context

```mermaid
graph TD
    transactions[Transactions Queue]:::yellowBox
    
    detector{Fraud Detector}:::greenBox
    
    monitor[Log Monitor]:::yellowBox
    alert[Alert Queue]:::yellowBox
    
    alarmSystem[Alarm System]
    notifyChannel[Notify Channel]:::yellowBox
    
    admin((Admin))
    
    admin -->|Config policy| monitor
    monitor -->|tigger| notifyChannel 
    notifyChannel -->|notify| admin
    alarmSystem --> |subscribe| alert
    alarmSystem --> |trigger| notifyChannel
    detector --> |HIGH RISK DETECTED: publish| alert
    detector --> |RISK DETECTED: write log| monitor
    detector --> |subscribe| transactions

    classDef greenBox fill:#c2e0c6,stroke:#006100,color:#000
    classDef redBox   fill:#f4b084,stroke:#8f0000,color:#fff
    classDef blueBox  fill:#9cc3e5,stroke:#002060,color:#fff
    classDef yellowBox fill:#ffe699,stroke:#bf9000,color:#000
%%    User -->|下单/查单| System
```
- Fraud Detector is the deployment on GKE
- Boxes in yellow color are services from GCP
- Alarm System is what may extend the ways to notify Admin when HIGH RISK DETECTED. It can be SMS / IM webhook etc. It's not included in this project but as a possible extension.

### 2. Containers & Deployment

```mermaid

graph LR
pubsub[Google PubSub]
monitor[Google Monitor]
subgraph "GKE"
deployment[Deployment<br/>Fraud Detector]
hpa[HPA]
end
    deployment --> |subscribe| pubsub
    monitor --> |get UNACK count| pubsub
    hpa --> |read metric| monitor
    hpa --> |auto scale| deployment
```

### 3. Components

```mermaid
graph TD
    subgraph "Fraud Detector (Java/Spring Boot)"
        txSub[PubSubSubscriber]
        app[FraudDetectorService]
        ruleEngine[RuleEngine]
        alertService[AlertService]
        loggingService[loggingService]

    end
    txSub --> app 
    app --> ruleEngine
    app --> alertService
    app --> loggingService

```

### 4. Sequence
```mermaid
%% docs/diagrams/05-sequence.mmd
sequenceDiagram
    participant PS_TX as PubSub Transaction
    participant FD as Fraud Detector
    participant PS_ALERT as PubSub Alert
    participant LOG as Log Monitor
    
    PS_TX->>FD: new transaction
    FD->>PS_ALERT: high risk detected, publish
    PS_ALERT->>FD: ok
    FD->>LOG: risk detected, write log
    LOG->>FD: log flushed
    FD->>PS_TX: ack
```
## Deploy to GCP
<a id="deployment"></a> 

### 1. Prerequisites
- GCP account
- Enable: GKE, Artifact Registry, PubSub, Logging, Monitor, Cloud Logging API
- CLI: gcloud, docker, kubectl

### 2. PubSub Configuration
```shell
# prepare for a dead letter topic
gcloud pubsub topics create fraud-dlq
gcloud pubsub subscriptions create fraud-dlq-sub --topic=fraud-dlq

# transaction topic
gcloud pubsub topics create $TOPIC
# if nack more than 5 times, the transaction will be send to dead-letter-topic
gcloud pubsub subscriptions create $SUBSCRIPTION \
  --topic=$TOPIC \
  --dead-letter-topic=fraud-dlq \
  --max-delivery-attempts=5

# alert topic
gcloud pubsub topics create $ALERT_TOPIC
gcloud pubsub subscriptions create $ALERT_SUBSCRIPTION \
  --topic=$ALERT_TOPIC

```


### 3. GKE configuration
#### (1) Artifact Registry
```shell
gcloud artifacts repositories create $REPO \
  --repository-format=docker \
  --location=$REGION
```

Prepare for the image, by running:
```shell
gcloud auth configure-docker $REGION-docker.pkg.dev

docker build -t $REGION-docker.pkg.dev/$PROJECT_ID/$REPO/$IMAGE:$TAG .
docker push $REGION-docker.pkg.dev/$PROJECT_ID/$REPO/$IMAGE:$TAG
```


#### (2) Service Account
First of all, create a GKE cluster.

Create a GSA (Google Service Account) and add the roles to it: Artifact Registry Administrator
- Logs Writer 
- Pub/Sub Publisher 
- Pub/Sub Subscriber

Create KSA (Kubernetes Service Account), eg: fraud-svc-ksa
```shell
kubectl create namespace fraud
kubectl create serviceaccount fraud-svc-ksa \
    --namespace fraud
```

Bind GSA and KSA (fraud-svc-ksa in namespace fraud)
```shell
gcloud iam service-accounts add-iam-policy-binding \
    $GSA \
    --role roles/iam.workloadIdentityUser \
    --member "serviceAccount:$PROJECT_ID.svc.id.goog[fraud/fraud-svc-ksa]"

kubectl annotate serviceaccount   --namespace fraud fraud-svc-ksa   iam.gke.io/gcp-service-account=$GSA
```

#### (3) Deploying by Helm
In path ./deploy/helm, there are configurations to deploy the pods.

Before deployment, please check the "values.yaml" and modify necessary fields.

Then run:
```shell
helm install $RELEASE_NAME ./fraud-detector
```



## Testing
<a id="testing"></a> 

### 1. Unit Test and Integration Test
In order to complete IT, "application-test.yaml" should be set.

Jacoco is used to generate the coverage report for unit test and integration test. Test reports are located in path "/docs/reports/jacoco".

### 2. Resilience test

#### (1) Install litmus
Configurations are as following:
```shell

helm repo add litmuschaos https://litmuschaos.github.io/litmus-helm/

helm repo update

kubectl create namespace litmus

helm install chaos litmuschaos/litmus \
  --namespace=litmus \
  --set portal.frontend.service.type=NodePort
```
Then set the port forward of frontend project (port 8185). Using loadBalancer to get External IP and login to Litmus WebUI.

Notices: following bug may stop the experiment in state "QUEUED". Workaround is to remove the template code in chaos experiment YAML.
Please refer to: https://github.com/litmuschaos/litmus/issues/4246

### (2) HTTP Probe
- HTTP Probe is used to determine the status of service. 
- Since if the service is impacted, messages in Pub/Sub will be failed to acked. After 5 times of retry, the messages will be sent the dead letter topic as configured in previous sections.
If the subscription of dead letter queue can get messages, it means the status is not good and may be congested. 
- So from Fraud Detector Deployment, an HTTP API is provided to indicate whether dead letter queue is empty. If Empty, return 200 ok; otherwise return 500 error; 
- This API is used as the resilience probing in Litmus chaos experiment.

### (3) Resilience Test
- Use TrafficRunner to batch send messages to PubSub.
- At the same time, run chaos experiments from litmus to delete PODs

### (4) Report
- /docs/reports/litmus-report.json

## Inside the Architecture
<a id="inside"></a>
- Low latency: since low latency is first priority, transaction messages are handled immediately.
- Reliable: before log flushed and alert published, transaction messages will not be acked. This is to make sure no log or alert lost.
- Extensible: admin user can configure the Google Monitor by adding policy. This is flexible for different situations of notification. Furthermore, for HIGH RISK cases, Pub/Sub is used to notify "downstream" teams. They may use SMS or IM to notify Admin ASAP.
- Auto-scale: HPA use UNACK msg count to determine whether it is congestion. If yes, more pods are created to shorten the latency time.


## Future Work
<a id="future"></a>
- Since it's a simple rule-based system, the rules are now configured by using ENV variable. In production, Redis should be used to cache the rules. Eg. amount and risky countries rules should be read from Redis. And suspicious accounts should be store in Redis SET and update in real time.
- The rule engine may also be upgraded to support weights of different rules to calculate the risk score.
- Add the rule of transaction frequency by using Redis to cumulate the fraud status.
- For resilience test, produce more chaos (pod-cpu-hog, pod-network-loss, pod-memory-hog) to verify; Consider latency metric as the probe configuration in chaos experiments.









