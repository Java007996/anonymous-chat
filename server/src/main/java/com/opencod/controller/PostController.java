package com.opencod.controller;

import com.opencod.model.dto.Result;
import com.opencod.model.entity.Post;
import com.opencod.model.entity.PostReply;
import com.opencod.service.AuthService;
import com.opencod.service.PostService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/post")
public class PostController {

    @Autowired
    private PostService postService;

    @Autowired
    private AuthService authService;

    @PostMapping
    public Result<Post> createPost(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        String content = request.get("content");
        String tag = request.get("tag");
        if (content == null || content.trim().isEmpty()) {
            return Result.error("内容不能为空");
        }
        Post post = postService.createPost(userId, content.trim(), tag);
        return Result.success(post);
    }

    @GetMapping("/list")
    public Result<List<Post>> getPostList(
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        List<Post> posts = postService.getPostList(tag, page, size);
        return Result.success(posts);
    }

    @GetMapping("/my")
    public Result<List<Post>> getMyPosts(
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long userId = getUserIdFromRequest(request);
        List<Post> posts = postService.getMyPosts(userId, page, size);
        return Result.success(posts);
    }

    @GetMapping("/liked")
    public Result<List<Post>> getLikedPosts(
            HttpServletRequest request,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Long userId = getUserIdFromRequest(request);
        List<Post> posts = postService.getLikedPosts(userId, page, size);
        return Result.success(posts);
    }

    @GetMapping("/{id}")
    public Result<Post> getPost(@PathVariable Long id) {
        Post post = postService.getPost(id);
        if (post == null) {
            return Result.error("帖子不存在");
        }
        return Result.success(post);
    }

    @GetMapping("/{id}/replies")
    public Result<List<PostReply>> getReplies(@PathVariable Long id) {
        List<PostReply> replies = postService.getReplies(id);
        return Result.success(replies);
    }

    @PostMapping("/{id}/reply")
    public Result<PostReply> createReply(@PathVariable Long id, @RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        String content = request.get("content");
        if (content == null || content.trim().isEmpty()) {
            return Result.error("回复内容不能为空");
        }
        PostReply reply = postService.createReply(id, userId, content.trim());
        return Result.success(reply);
    }

    @PostMapping("/{id}/like")
    public Result<Boolean> toggleLike(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        boolean liked = postService.toggleLike(id, userId);
        return Result.success(liked);
    }

    @GetMapping("/{id}/liked")
    public Result<Boolean> isLiked(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        boolean liked = postService.isLiked(id, userId);
        return Result.success(liked);
    }

    private Long getUserIdFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return authService.getUserIdFromToken(token);
        }
        return null;
    }
}
