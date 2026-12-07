package ru.practicum.shareit.item.mapper;

import ru.practicum.shareit.item.dto.CommentCreateDto;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.model.Comment;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.model.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommentMapper {

    public static Comment toComment(CommentCreateDto dto, Item item, User author) {
        if (dto == null) {
            return null;
        }
        Comment comment = new Comment();
        comment.setItem(item);
        comment.setAuthor(author);
        comment.setText(dto.getText());
        comment.setCreated(LocalDateTime.now());
        return comment;
    }

    public static CommentDto toDto(Comment comment) {
        if (comment == null) {
            return null;
        }
        User author = comment.getAuthor();
        String authorName = author != null ? author.getName() : null;

        CommentDto dto = new CommentDto();
        dto.setId(comment.getId());
        dto.setText(comment.getText());
        dto.setAuthorName(authorName);
        dto.setCreated(comment.getCreated());
        return dto;
    }

    public static List<CommentDto> toDtoList(List<Comment> comments) {
        if (comments == null || comments.isEmpty()) {
            return List.of();
        }
        return comments.stream()
                .map(CommentMapper::toDto)
                .toList();
    }

    public static Map<Long, List<CommentDto>> toDtoMapByItem(List<Comment> comments) {
        Map<Long, List<CommentDto>> byItem = new HashMap<>();
        if (comments == null || comments.isEmpty()) {
            return byItem;
        }
        for (Comment comment : comments) {
            byItem.computeIfAbsent(comment.getItem().getId(), k -> new ArrayList<>())
                    .add(toDto(comment));
        }
        return byItem;
    }
}
