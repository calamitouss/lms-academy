package com.route.lms.course.service;

import com.route.lms.course.entity.Tag;
import com.route.lms.course.repository.TagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TagService {

    private final TagRepository tagRepository;

    @Transactional
    public Set<Tag> findOrCreate(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return new HashSet<>();
        }
        Set<String> missing = names.stream()
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        Set<Tag> tags = new HashSet<>(tagRepository.findByNameIn(missing));
        tags.forEach(tag -> missing.remove(tag.getName()));
        missing.forEach(name -> tags.add(tagRepository.save(Tag.builder().name(name).build())));
        return tags;
    }
}
