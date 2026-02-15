package com.example.product_service.infrastructure.persistence;

import com.example.product_service.domain.model.attribute.Attr;
import com.example.product_service.domain.model.attribute.valueobject.AttrId;
import com.example.product_service.domain.repository.AttrRepository;
import com.example.product_service.infrastructure.persistence.jpa.entity.AttrJpaEntity;
import com.example.product_service.infrastructure.persistence.jpa.repository.AttrJpaRepository;
import com.example.product_service.infrastructure.persistence.mapper.AttrMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AttrRepositoryImpl implements AttrRepository {

    private final AttrJpaRepository jpaRepository;
    private final AttrMapper mapper;

    @Override
    public Attr save(Attr attr) {
        AttrJpaEntity entity = mapper.toJpaEntity(attr);
        AttrJpaEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Attr> findById(AttrId id) {
        return jpaRepository.findByIdWithValues(id.value())
            .map(mapper::toDomain);
    }

    @Override
    public Optional<Attr> findByCode(String code) {
        return jpaRepository.findByCodeWithValues(code)
            .map(mapper::toDomain);
    }

    @Override
    public List<Attr> findAll() {
        return jpaRepository.findAllWithValues().stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public boolean existsById(AttrId id) {
        return jpaRepository.existsById(id.value());
    }

    @Override
    public boolean existsByCode(String code) {
        return jpaRepository.existsByCode(code);
    }

    @Override
    public void delete(AttrId id) {
        jpaRepository.deleteById(id.value());
    }
}
