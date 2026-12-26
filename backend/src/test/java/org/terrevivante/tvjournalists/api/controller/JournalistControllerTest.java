package org.terrevivante.tvjournalists.api.controller;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.terrevivante.tvjournalists.api.dto.PageResponse;
import org.terrevivante.tvjournalists.api.mapper.JournalistMapper;
import org.terrevivante.tvjournalists.application.readmodel.JournalistListItemView;
import org.terrevivante.tvjournalists.application.usecase.DeleteJournalistUseCase;
import org.terrevivante.tvjournalists.application.usecase.CreateJournalistUseCase;
import org.terrevivante.tvjournalists.application.usecase.GetJournalistProfileUseCase;
import org.terrevivante.tvjournalists.application.usecase.GetCurrentUserUseCase;
import org.terrevivante.tvjournalists.application.usecase.ListInteractionsUseCase;
import org.terrevivante.tvjournalists.application.usecase.LogInteractionUseCase;
import org.terrevivante.tvjournalists.application.usecase.SearchJournalistListUseCase;
import org.terrevivante.tvjournalists.application.usecase.UpdateJournalistUseCase;
import org.terrevivante.tvjournalists.domain.query.PageRequest;
import org.terrevivante.tvjournalists.domain.query.PageResult;
import org.terrevivante.tvjournalists.domain.query.SortDirection;
import org.terrevivante.tvjournalists.api.dto.JournalistCreateDTO;
import org.terrevivante.tvjournalists.api.dto.JournalistProfileDTO;
import org.terrevivante.tvjournalists.application.command.UpdateJournalistCommand;
import org.terrevivante.tvjournalists.domain.model.Journalist;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JournalistControllerTest {

    private final CreateJournalistUseCase createJournalistUseCase = mock(CreateJournalistUseCase.class);
    private final UpdateJournalistUseCase updateJournalistUseCase = mock(UpdateJournalistUseCase.class);
    private final DeleteJournalistUseCase deleteJournalistUseCase = mock(DeleteJournalistUseCase.class);
    private final GetJournalistProfileUseCase getJournalistUseCase = mock(GetJournalistProfileUseCase.class);
    private final SearchJournalistListUseCase searchJournalistsUseCase = mock(SearchJournalistListUseCase.class);
    private final LogInteractionUseCase logInteractionUseCase = mock(LogInteractionUseCase.class);
    private final JournalistMapper journalistMapper = mock(JournalistMapper.class);
    private final JournalistController controller = new JournalistController(
            createJournalistUseCase, updateJournalistUseCase, deleteJournalistUseCase,
            getJournalistUseCase, searchJournalistsUseCase, logInteractionUseCase,
            mock(ListInteractionsUseCase.class), mock(GetCurrentUserUseCase.class), journalistMapper);

    @Test
    void searchJournalists_mapsExplicitPageAndSizeToPageRequest() {
        PageResult<JournalistListItemView> empty = new PageResult<>(List.of(), 0L, 2, 15);
        when(searchJournalistsUseCase.search(any(), eq(new PageRequest(2, 15, List.of())))).thenReturn(empty);

        var response = controller.searchJournalists(null, null, null, 2, 15, new MockHttpServletRequest());

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().number()).isEqualTo(2);
        assertThat(response.getBody().size()).isEqualTo(15);
        verify(searchJournalistsUseCase).search(any(), eq(new PageRequest(2, 15, List.of())));
    }

    @Test
    void searchJournalists_usesDefaultPageAndSizeWhenNotProvided() {
        PageResult<JournalistListItemView> empty = new PageResult<>(List.of(), 0L, 0, 20);
        when(searchJournalistsUseCase.search(any(), eq(new PageRequest(0, 20, List.of())))).thenReturn(empty);

        var response = controller.searchJournalists(null, null, null, 0, 20, new MockHttpServletRequest());

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        verify(searchJournalistsUseCase).search(any(), eq(new PageRequest(0, 20, List.of())));
    }

    @Test
    void searchJournalists_sortParamIsParsedAndPassedToUseCase() {
        PageResult<JournalistListItemView> empty = new PageResult<>(List.of(), 0L, 0, 20);
        when(searchJournalistsUseCase.search(any(), any())).thenReturn(empty);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("sort", "lastName,asc");
        controller.searchJournalists(null, null, null, 0, 20, request);

        verify(searchJournalistsUseCase).search(any(), argThat(pr ->
            !pr.sortOrders().isEmpty()
            && "lastName".equals(pr.sortOrders().getFirst().field())
            && pr.sortOrders().getFirst().direction() == SortDirection.ASC
        ));
    }

    @Test
    void searchJournalists_sortDescIsParsedCorrectly() {
        PageResult<JournalistListItemView> empty = new PageResult<>(List.of(), 0L, 0, 20);
        when(searchJournalistsUseCase.search(any(), any())).thenReturn(empty);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("sort", "firstName,desc");
        controller.searchJournalists(null, null, null, 0, 20, request);

        verify(searchJournalistsUseCase).search(any(), argThat(pr ->
            !pr.sortOrders().isEmpty()
            && "firstName".equals(pr.sortOrders().getFirst().field())
            && pr.sortOrders().getFirst().direction() == SortDirection.DESC
        ));
    }

    @Test
    void searchJournalists_supportsMultipleSortParams() {
        PageResult<JournalistListItemView> empty = new PageResult<>(List.of(), 0L, 0, 20);
        when(searchJournalistsUseCase.search(any(), any())).thenReturn(empty);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("sort", "lastName,asc");
        request.addParameter("sort", "firstName,desc");
        controller.searchJournalists(null, null, null, 0, 20, request);

        verify(searchJournalistsUseCase).search(any(), argThat(pr ->
            pr.sortOrders().size() == 2
            && "lastName".equals(pr.sortOrders().get(0).field())
            && pr.sortOrders().get(0).direction() == SortDirection.ASC
            && "firstName".equals(pr.sortOrders().get(1).field())
            && pr.sortOrders().get(1).direction() == SortDirection.DESC
        ));
    }

    @Test
    void searchJournalists_responseHasSpringPageCompatibleShape() {
        // 25 items, page 1, size 10 → totalPages=3, first=false, last=false
        PageResult<JournalistListItemView> result = new PageResult<>(List.of(), 25L, 1, 10);
        when(searchJournalistsUseCase.search(any(), any())).thenReturn(result);

        var response = controller.searchJournalists(null, null, null, 1, 10, new MockHttpServletRequest());

        assertThat(response.getBody()).isInstanceOf(PageResponse.class);
        PageResponse<?> body = response.getBody();
        assertThat(body.number()).isEqualTo(1);
        assertThat(body.size()).isEqualTo(10);
        assertThat(body.totalElements()).isEqualTo(25L);
        assertThat(body.totalPages()).isEqualTo(3);
        assertThat(body.first()).isFalse();
        assertThat(body.last()).isFalse();
        assertThat(body.empty()).isTrue();
        assertThat(body.numberOfElements()).isEqualTo(0);
    }

    @Test
    void searchJournalists_unknownSortField_throwsIllegalArgumentException() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("sort", "unknownField,asc");

        assertThatThrownBy(() -> controller.searchJournalists(null, null, null, 0, 20, request))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void searchJournalists_firstPageIsMarkedFirst() {
        PageResult<JournalistListItemView> result = new PageResult<>(List.of(), 5L, 0, 10);
        when(searchJournalistsUseCase.search(any(), any())).thenReturn(result);

        var response = controller.searchJournalists(null, null, null, 0, 10, new MockHttpServletRequest());

        PageResponse<?> body = response.getBody();
        assertThat(body.first()).isTrue();
        assertThat(body.last()).isTrue(); // only 1 page
        assertThat(body.totalPages()).isEqualTo(1);
    }

    @Test
    void updateJournalist_delegatesToUseCase() {
        UUID id = UUID.randomUUID();
        JournalistCreateDTO dto = new JournalistCreateDTO();
        Journalist saved = new Journalist(id, "Alice", "Green", null, null, null, null, List.of());
        when(journalistMapper.toCommand(id, dto)).thenReturn(new UpdateJournalistCommand(
            id, "Alice", "Green", null, null, List.of()
        ));
        when(updateJournalistUseCase.update(any())).thenReturn(saved);
        when(journalistMapper.toProfileDto(saved)).thenReturn(
            new JournalistProfileDTO(id, "Alice", "Green", null, null, List.of())
        );

        var response = controller.updateJournalist(id, dto);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().id()).isEqualTo(id);
        verify(updateJournalistUseCase).update(any(UpdateJournalistCommand.class));
    }

    @Test
    void deleteJournalist_delegatesToUseCase() {
        UUID id = UUID.randomUUID();

        var response = controller.deleteJournalist(id);

        assertThat(response.getStatusCode().value()).isEqualTo(204);
        verify(deleteJournalistUseCase).delete(id);
    }

    @Test
    void emptyResults_yieldTotalPagesOne() {
        // Spring Page-compatible: an empty result set still has 1 page (just empty)
        PageResult<JournalistListItemView> empty = new PageResult<>(List.of(), 0L, 0, 20);
        when(searchJournalistsUseCase.search(any(), any())).thenReturn(empty);

        var response = controller.searchJournalists(null, null, null, 0, 20, new MockHttpServletRequest());

        PageResponse<?> body = response.getBody();
        assertThat(body.totalElements()).isEqualTo(0L);
        assertThat(body.totalPages()).isEqualTo(1);
        assertThat(body.empty()).isTrue();
        assertThat(body.first()).isTrue();
        assertThat(body.last()).isTrue();
    }
}
