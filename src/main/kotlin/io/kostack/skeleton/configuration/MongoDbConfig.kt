package io.kostack.skeleton.configuration

import io.github.kostack.fixtures.FixtureLoadEvent
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.boot.persistence.autoconfigure.EntityScanner
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.event.EventListener
import org.springframework.data.annotation.TypeAlias
import org.springframework.data.mongodb.MongoManagedTypes
import org.springframework.data.mongodb.config.EnableReactiveMongoAuditing
import org.springframework.data.mongodb.core.ReactiveMongoTemplate
import org.springframework.data.mongodb.core.index.IndexDefinition
import org.springframework.data.mongodb.core.index.MongoPersistentEntityIndexResolver
import org.springframework.data.mongodb.core.mapping.Document
import org.springframework.data.mongodb.core.mapping.MongoMappingContext
import org.springframework.data.mongodb.repository.config.EnableReactiveMongoRepositories
import reactor.core.publisher.Flux

@Configuration
@EnableReactiveMongoAuditing
@EnableReactiveMongoRepositories(basePackages = ["io.kostack.skeleton.db.mongodb.repository"])
class MongoDbConfig(
  private val mongoTemplate: ReactiveMongoTemplate,
  private val mongoMappingContext: MongoMappingContext
) {
  @EventListener(ApplicationReadyEvent::class)
  fun onApplicationReady() {
    initIndices().blockLast()
  }

  @EventListener(FixtureLoadEvent::class)
  fun onFixtureLoad() {
    initIndices().blockLast()
  }

  fun initIndices(): Flux<String> =
    Flux
      .fromIterable(mongoMappingContext.persistentEntities)
      .filter { it.isAnnotationPresent(Document::class.java) }
      .flatMap { entity ->
        val indexOps = mongoTemplate.indexOps(entity.type)
        Flux
          .fromIterable(resolveIndices(entity.type))
          .flatMap { indexDefinition -> indexOps.createIndex(indexDefinition) }
      }

  fun resolveIndices(type: Class<*>): List<IndexDefinition> {
    val entity = mongoMappingContext.getRequiredPersistentEntity(type)
    val embeddedDocumentPaths =
      entity
        .filter { it.isEntity && it.actualType.isAnnotationPresent(Document::class.java) }
        .map { "${it.fieldName}." }
    return MongoPersistentEntityIndexResolver(mongoMappingContext)
      .resolveIndexFor(type)
      .filter { index -> index.indexKeys.keys.none { key -> embeddedDocumentPaths.any { key.startsWith(it) } } }
  }

  companion object {
    @Bean
    @JvmStatic
    fun mongoManagedTypes(applicationContext: ApplicationContext): MongoManagedTypes =
      MongoManagedTypes.fromIterable(
        EntityScanner(applicationContext).scan(Document::class.java, TypeAlias::class.java)
      )
  }
}
