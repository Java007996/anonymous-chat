package com.opencod.service;

import com.opencod.mapper.PostMapper;
import com.opencod.model.entity.Post;
import com.opencod.model.entity.PostLike;
import com.opencod.model.entity.PostReply;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;

@Service
public class PostService {

    @Autowired
    private PostMapper postMapper;

    private final Random random = new Random();

    public Post createPost(Long userId, String content, String tag) {
        String nickname = generateNickname();
        Post post = new Post();
        post.setUserId(userId);
        post.setNickname(nickname);
        post.setContent(content);
        post.setTag(tag);
        post.setLikeCount(0);
        post.setReplyCount(0);
        postMapper.insert(post);
        return post;
    }

    public Post getPost(Long id) {
        return postMapper.findById(id);
    }

    public List<Post> getPostList(String tag, int page, int size) {
        return postMapper.findByPage(tag, (page - 1) * size, size);
    }

    public List<Post> getMyPosts(Long userId, int page, int size) {
        return postMapper.findByUserId(userId, (page - 1) * size, size);
    }

    public List<Post> getLikedPosts(Long userId, int page, int size) {
        return postMapper.findLikedByUserId(userId, (page - 1) * size, size);
    }

    public PostReply createReply(Long postId, Long userId, String content) {
        String nickname = generateNickname();
        PostReply reply = new PostReply();
        reply.setPostId(postId);
        reply.setUserId(userId);
        reply.setNickname(nickname);
        reply.setContent(content);
        postMapper.insertReply(reply);
        postMapper.incrementReplyCount(postId);
        return reply;
    }

    public List<PostReply> getReplies(Long postId) {
        return postMapper.findRepliesByPostId(postId);
    }

    public boolean toggleLike(Long postId, Long userId) {
        PostLike existing = postMapper.findLike(postId, userId);
        if (existing != null) {
            postMapper.deleteLike(postId, userId);
            postMapper.decrementLikeCount(postId);
            return false;
        } else {
            PostLike like = new PostLike();
            like.setPostId(postId);
            like.setUserId(userId);
            postMapper.insertLike(like);
            postMapper.incrementLikeCount(postId);
            return true;
        }
    }

    public boolean isLiked(Long postId, Long userId) {
        return postMapper.findLike(postId, userId) != null;
    }

    private String generateNickname() {
        String[] prefixes = {"匿名", "神秘", "快乐", "温柔", "可爱"};
        String[] suffixes = {"熊猫", "兔子", "猫咪", "狐狸", "企鹅"};
        return prefixes[random.nextInt(prefixes.length)] + suffixes[random.nextInt(suffixes.length)] + "#" + (1000 + random.nextInt(9000));
    }
}
