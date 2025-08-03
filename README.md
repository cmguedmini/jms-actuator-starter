# JMS Actuator Starter

Un starter Spring Boot générique pour la découverte automatique et le contrôle des listeners JMS via Actuator. Cette solution plug-and-play s'intègre dans n'importe quelle application Spring Boot utilisant JMS sans modification de code.

## Fonctionnalités

- 🔍 **Découverte automatique** des listeners JMS annotés avec `@JmsListener`
- 🎛️ **Contrôle via Actuator** : start, stop, restart des listeners
- 📊 **Health Indicator** pour surveiller l'état des listeners
- 🔌 **Compatible** avec IBM MQ et ActiveMQ
- 🚀 **Plug-and-play** : aucune modification de code nécessaire
- ⚡ **Java 21** et **Spring Boot 3** ready

## Installation

Ajoutez la dépendance Maven à votre projet :

```xml
<dependency>
    <groupId>com.example</groupId>
    <artifactId>jms-actuator-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Configuration

Le starter s'active automatiquement. Configuration optionnelle dans `application.properties` :

```properties
# JMS Management Configuration
management.jms.enabled=true
management.jms.auto-discover=true
management.jms.include-details=true
management.jms.operation-timeout=5000

# Actuator Configuration
management.endpoints.web.exposure.include=health,info,jms
management.endpoint.jms.enabled=true
management.endpoint.health.show-details=always

# Health Indicator Configuration
management.health.jmsListeners.enabled=true
```

## Utilisation

### Endpoints Actuator

Une fois le starter ajouté, les endpoints suivants sont disponibles :

#### Lister tous les listeners
```bash
GET /actuator/jms
```

Réponse :
```json
{
  "listeners": {
    "myListener": {
      "id": "myListener",
      "destination": "my.queue",
      "status": "RUNNING",
      "messagesProcessed": 42,
      "lastStarted": "2024-01-15T10:30:00"
    }
  },
  "total": 1,
  "running": 1,
  "stopped": 0,
  "error": 0
}
```

#### Obtenir un listener spécifique
```bash
GET /actuator/jms/{listenerId}
```

#### Démarrer des listeners
```bash
# Démarrer tous les listeners
POST /actuator/jms

# Démarrer un listener spécifique
POST /actuator/jms/{listenerId}
```

#### Arrêter des listeners
```bash
# Arrêter tous les listeners
DELETE /actuator/jms

# Arrêter un listener spécifique
DELETE /actuator/jms/{listenerId}
```

#### Redémarrer un listener
```bash
POST /actuator/jms/{listenerId}/restart
```

### Health Check

Le health indicator `jmsListeners` est automatiquement ajouté :

```bash
GET /actuator/health
```

Réponse :
```json
{
  "status": "UP",
  "components": {
    "jmsListeners": {
      "status": "UP",
      "details": {
        "total": 2,
        "running": 2,
        "stopped": 0,
        "error": 0,
        "listener.myListener": {
          "status": "RUNNING",
          "destination": "my.queue",
          "messagesProcessed": 42,
          "errorDetails": "none"
        }
      }
    }
  }
}
```

## Exemples d'intégration

### Avec ActiveMQ

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-activemq</artifactId>
</dependency>
<dependency>
    <groupId>com.example</groupId>
    <artifactId>jms-actuator-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

```properties
spring.activemq.broker-url=tcp://localhost:61616
spring.activemq.user=admin
spring.activemq.password=admin
```

### Avec IBM MQ

```xml
<dependency>
    <groupId>com.ibm.mq</groupId>
    <artifactId>mq-jms-spring-boot-starter</artifactId>
    <version>3.2.4</version>
</dependency>
<dependency>
    <groupId>com.example</groupId>
    <artifactId>jms-actuator-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

```properties
ibm.mq.queueManager=QM1
ibm.mq.channel=DEV.ADMIN.SVRCONN
ibm.mq.connName=localhost(1414)
ibm.mq.user=admin
ibm.mq.password=passw0rd
```

### Listeners JMS

Vos listeners JMS existants fonctionnent sans modification :

```java
@Component
public class MyJmsListener {

    @JmsListener(id = "orderListener", destination = "order.queue")
    public void handleOrder(Order order) {
        // Traitement de la commande
    }

    @JmsListener(id = "notificationListener", destination = "notification.topic")
    public void handleNotification(String notification) {
        // Traitement de la notification
    }
}
```

## Monitoring et observabilité

### Métriques personnalisées

Le starter expose automatiquement des métriques via Micrometer :

- Nombre de listeners par statut
- Messages traités par listener
- Temps de traitement des opérations

### Logs

Les opérations sont loggées au niveau INFO :

```
2024-01-15 10:30:00 INFO  JmsManagementService - Started JMS listener: orderListener
2024-01-15 10:30:01 INFO  JmsManagementService - Stopped JMS listener: orderListener
```

## Tests

Exécuter les tests :

```bash
mvn test
```

Les tests incluent :
- Découverte automatique des listeners
- Opérations start/stop/restart
- Health indicator
- Endpoints actuator

## Configuration avancée

### Timeout des opérations

```properties
management.jms.operation-timeout=10000
```

### Désactiver la découverte automatique

```properties
management.jms.auto-discover=false
```

### Personnaliser les détails du health check

```properties
management.jms.include-details=false
```

## Compatibilité

- ✅ Java 21+
- ✅ Spring Boot 3.x
- ✅ IBM MQ 9.x
- ✅ Apache ActiveMQ 5.x/6.x
- ✅ Amazon SQS (via JMS)

## Contribution

Les contributions sont les bienvenues ! Merci de :

1. Fork le projet
2. Créer une branche feature
3. Commit vos changements
4. Push vers la branche
5. Ouvrir une Pull Request

## Licence

Ce projet est sous licence MIT. Voir le fichier LICENSE pour plus de détails.