package com.example.leviathan.review.facade;

import com.example.leviathan.member.db.entity.Member;
import com.example.leviathan.member.service.MemberService;
import com.example.leviathan.problem.db.entity.Problem;
import com.example.leviathan.problem.service.ProblemService;
import com.example.leviathan.review.db.entity.Review;
import com.example.leviathan.review.db.enums.AnswerVisibility;
import com.example.leviathan.review.facade.response.ReviewResponse;
import com.example.leviathan.review.service.CommandHistoryService;
import com.example.leviathan.review.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewFacadeTest {

    @Mock
    private ReviewService reviewService;

    @Mock
    private ProblemService problemService;

    @Mock
    private MemberService memberService;

    @Mock
    private CommandHistoryService commandHistoryService;

    @InjectMocks
    private ReviewFacade reviewFacade;

    private Problem problem;
    private Member owner;
    private Member other;
    private Member admin;

    @BeforeEach
    void setUp() {
        problem = Problem.create(null, "title", "question", "hint", 1);
        owner = member(1L, Member.create("owner@test.com", "owner", "encrypted", "owner", null));
        other = member(2L, Member.create("other@test.com", "other", "encrypted", "other", null));
        admin = member(3L, Member.createAdmin("admin", "encrypted"));
        ReflectionTestUtils.setField(problem, "id", 10L);
    }

    @Test
    @DisplayName("전체 조회는 공개되지 않은 답안을 가린다")
    void getAllReviews_MasksPrivateAnswers() {
        Review privateReview = new Review(problem, owner, "secret", Review.RIGHT);
        Review publicReview = new Review(problem, owner, "shared", Review.RIGHT);
        publicReview.changeVisibility(AnswerVisibility.PUBLIC);
        when(reviewService.findAll()).thenReturn(List.of(privateReview, publicReview));

        List<ReviewResponse> responses = reviewFacade.getAllReviews();

        assertNull(responses.get(0).answer());
        assertEquals("shared", responses.get(1).answer());
        assertEquals("owner", responses.get(0).memberId());
        assertEquals(1L, responses.get(0).isRight());
    }

    @Test
    @DisplayName("문제별 조회는 정답일 때만 공개인 답안을 오답이면 가린다")
    void findByProblemIdReview_MasksWrongAnswerWhenPublicIfCorrect() {
        Review correct = new Review(problem, owner, "right", Review.RIGHT);
        Review wrong = new Review(problem, owner, "wrong", Review.WRONG);
        correct.changeVisibility(AnswerVisibility.PUBLIC_IF_CORRECT);
        wrong.changeVisibility(AnswerVisibility.PUBLIC_IF_CORRECT);
        when(problemService.getProblem(10L)).thenReturn(problem);
        when(reviewService.findByProblem(problem)).thenReturn(List.of(correct, wrong));

        List<ReviewResponse> responses = reviewFacade.findByProblemIdReview(10L);

        assertEquals("right", responses.get(0).answer());
        assertNull(responses.get(1).answer());
    }

    @Test
    @DisplayName("내 제출 기록 조회는 비공개 답안도 그대로 보여준다")
    void findByMemberIdReview_ShowsOwnAnswers() {
        Review review = new Review(problem, owner, "secret", Review.WRONG);
        when(memberService.getMemberId(1L)).thenReturn(owner);
        when(reviewService.findByMember(owner)).thenReturn(List.of(review));

        assertEquals("secret", reviewFacade.findByMemberIdReview(1L).get(0).answer());
    }

    @Test
    @DisplayName("단건 조회는 제출자와 관리자에게만 비공개 답안을 보여준다")
    void findByReviewId_VisibleToOwnerAndAdminOnly() {
        Review review = new Review(problem, owner, "secret", Review.RIGHT);
        when(reviewService.getById(100L)).thenReturn(review);
        when(commandHistoryService.read(review)).thenReturn("secret");
        when(memberService.getMemberId(1L)).thenReturn(owner);
        when(memberService.getMemberId(2L)).thenReturn(other);
        when(memberService.getMemberId(3L)).thenReturn(admin);

        assertEquals("secret", reviewFacade.findByReviewId(100L, 1L).answer());
        assertEquals("secret", reviewFacade.findByReviewId(100L, 3L).answer());
        assertNull(reviewFacade.findByReviewId(100L, 2L).answer());
        verify(commandHistoryService, times(2)).read(review);
    }

    @Test
    @DisplayName("목록 조회는 저장소에 있는 명령어 기록을 읽지 않는다")
    void findByMemberIdReview_DoesNotReadCommandHistory() {
        Review review = Review.submit(problem, owner, "submissions/abc/", true);
        when(memberService.getMemberId(1L)).thenReturn(owner);
        when(reviewService.findByMember(owner)).thenReturn(List.of(review));

        assertNull(reviewFacade.findByMemberIdReview(1L).get(0).answer());
        verifyNoInteractions(commandHistoryService);
    }

    private Member member(final Long id, final Member member) {
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
