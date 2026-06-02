package com.opencod.mapper;

import com.opencod.model.entity.Post;
import com.opencod.model.entity.PostLike;
import com.opencod.model.entity.PostReply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface PostMapper {
    int insert(Post post);
    Post findById(Long id);
    List<Post> findByPage(@Param("tag") String tag, @Param("offset") int offset, @Param("limit") int limit);
    List<Post> findByUserId(@Param("userId") Long userId, @Param("offset") int offset, @Param("limit") int limit);
    int incrementLikeCount(Long postId);
    int decrementLikeCount(Long postId);
    int incrementReplyCount(Long postId);
    
    int insertReply(PostReply reply);
    List<PostReply> findRepliesByPostId(Long postId);
    
    PostLike findLike(@Param("postId") Long postId, @Param("userId") Long userId);
    int insertLike(PostLike like);
    int deleteLike(@Param("postId") Long postId, @Param("userId") Long userId);
    List<Post> findLikedByUserId(@Param("userId") Long userId, @Param("offset") int offset, @Param("limit") int limit);
}
