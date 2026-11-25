# Verifica, por algebra linear, que os caminhos basicos escolhidos sao linearmente
# independentes (posto da matriz caminho x aresta = V(G)) e cobrem todas as arestas.
# Requer Python 3 + numpy. Uso: python3 testes/verifica_base_caminhos.py
import numpy as np
def check(nome, N, E, caminhos):
    idx = {e:i for i,e in enumerate(E)}
    M=[]
    for c in caminhos:
        v=np.zeros(len(E))
        for a,b in zip(c,c[1:]): v[idx[(a,b)]]+=1
        M.append(v)
    M=np.array(M)
    cob=set(e for c in caminhos for e in zip(c,c[1:]))
    print(nome,"N=",N,"E=",len(E),"V(G)=",len(E)-N+2,"caminhos=",len(caminhos),"posto=",np.linalg.matrix_rank(M),"arestas cobertas=",len(cob),"/",len(E))
A_E=[(1,2),(2,3),(2,4),(2,8),(2,10),(3,9),(4,5),(4,6),(5,7),(6,7),(7,9),(8,9),(9,10)]
A_C=[[1,2,3,9,10],[1,2,4,5,7,9,10],[1,2,4,6,7,9,10],[1,2,8,9,10],[1,2,10]]
check("calcularAcrescimo",10,A_E,A_C)
P_E=[(1,2),(2,3),(2,6),(2,12),(3,4),(3,5),(4,5),(5,2),(6,7),(6,9),(7,8),(7,9),(8,9),(9,10),(9,12),(10,11),(10,13),(11,13),(12,13),(13,14)]
P_C=[[1,2,6,9,10,11,13,14],
     [1,2,3,4,5,2,6,9,10,11,13,14],
     [1,2,3,5,2,6,9,10,11,13,14],
     [1,2,3,4,5,2,6,7,9,10,11,13,14],
     [1,2,3,4,5,2,6,7,8,9,10,11,13,14],
     [1,2,12,13,14],
     [1,2,6,9,12,13,14],
     [1,2,6,9,10,13,14]]
check("processar",14,P_E,P_C)
